package com.saver365.app

import com.saver365.app.data.*
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Place
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    private val full = Backup(
        challenge = ChallengeRow(startEpochDay = LocalDate.of(2026, 12, 20).toEpochDay()),
        days = Engine.buildOrder(365, 7).mapIndexed { i, n -> DayRow(i, n, opened = i < 12, place = Place.entries.getOrNull(i)?.name) },
        plans = listOf(PlanRow(0, 365), PlanRow(11, 183), PlanRow(40, 5000)),
        entries = listOf(EntryRow(3, 2, 50_000, "BANK"), EntryRow(9, 4, -12_345, "UPI"), EntryRow(5_000_000_000, 364, 999_999_999_999, "OTHER")),
        settings = Settings(
            countryCode = "IN", theme = ThemeMode.DARK, reminderOn = true, reminderMinute = 1290, reminderAsked = true, place = Place.UPI,
            goalKind = GoalKind.OTHER, goalName = "माँ का \"gift\" \\ 🎁\n", goalMinor = 12_345_678_901, celebrated = setOf("days30", "goal100PHONE"),
            helpShownOn = 14, swapMonth = 202612, swapCount = 2, shareAmount = true, shareColor = CardColor.WHITE, vibration = false,
            shareUsage = false, counted = setOf("first_day", "streak_7"), lostStreakOn = 9,
        ),
    )
    private val file = BackupFile.write(full)

    private fun changed(change: JSONObject.() -> Unit) = JSONObject(file).apply(change).toString()
    /** Everything that came with version 5 is missing in an older file. */
    private fun old(version: Int, vararg missing: String) = changed {
        put("version", version)
        (listOf("shareUsage", "counted", "lostStreakOn") + missing).forEach { getJSONObject("settings").remove(it) }
    }
    private val before5 = full.settings.copy(shareUsage = null, counted = emptySet(), lostStreakOn = -1)
    private fun JSONObject.first(list: String) = getJSONArray(list).getJSONObject(0)
    private fun assertBad(text: String, what: String) {
        try {
            BackupFile.read(text)
        } catch (_: BadBackupException) {
            return
        }
        fail("Accepted: $what")
    }

    @Test fun backupAndRestoreGivesTheSameData() = assertEquals(full, BackupFile.read(file))

    @Test fun emptyChallengesAndShortYearsComeBackToo() {
        for (length in listOf(1, 2, 30, 365, 366)) {
            val b = Backup(
                ChallengeRow(startEpochDay = LocalDate.of(2028, 1, 1).toEpochDay()),
                Engine.buildOrder(length, 3).mapIndexed { i, n -> DayRow(i, n) }, listOf(PlanRow(0, 10)), emptyList(), Settings(),
            )
            assertEquals(b, BackupFile.read(BackupFile.write(b)))
        }
    }

    @Test fun fileHasAVersionNumber() = assertEquals(BackupFile.VERSION, JSONObject(file).getInt("version"))

    @Test fun firstVersionCanStillBeRead() = assertEquals(
        full.copy(settings = before5.copy(shareAmount = false, shareColor = CardColor.GREEN, vibration = true)),
        BackupFile.read(old(1, "shareAmount", "shareColor", "vibration")),
    )

    @Test fun secondVersionCanStillBeRead() = assertEquals(full.copy(settings = before5.copy(vibration = true)), BackupFile.read(old(2, "vibration")))

    @Test fun thirdAndFourthVersionCanStillBeRead() = listOf(3, 4).forEach { assertEquals(full.copy(settings = before5), BackupFile.read(old(it))) }

    @Test fun usageDataThatWasNeverTouchedStaysOpen() {
        val b = full.copy(settings = full.settings.copy(shareUsage = null))
        assertEquals(b, BackupFile.read(BackupFile.write(b)))
    }

    @Test fun everyCardColourIsKept() = CardColor.entries.forEach {
        val b = full.copy(settings = full.settings.copy(shareColor = it))
        assertEquals(b, BackupFile.read(BackupFile.write(b)))
    }

    @Test fun newerVersionIsRefused() {
        assertThrows(NewerBackupException::class.java) { BackupFile.read(changed { put("version", BackupFile.VERSION + 1) }) }
    }

    @Test fun cutOffFileIsRefused() {
        for (length in 0 until file.trimEnd().length step 97) assertBad(file.take(length), "first $length characters")
        assertBad(file.trimEnd().dropLast(1), "last bracket missing")
    }

    @Test fun otherFilesAreRefused() {
        for (text in listOf("", "hello", "[]", "{}", "null", "Date,Type,Day number", "{\"app\":\"Other\",\"version\":1}")) assertBad(text, text)
    }

    @Test fun everyMissingPartIsRefused() {
        val root = JSONObject(file)
        for (key in root.keys().asSequence().toList()) assertBad(changed { remove(key) }, "without $key")
        for (part in listOf("challenge", "goal", "settings")) {
            for (key in root.getJSONObject(part).keys().asSequence().toList()) assertBad(changed { getJSONObject(part).remove(key) }, "without $part.$key")
        }
        for (list in listOf("days", "plans", "entries")) {
            for (key in root.first(list).keys().asSequence().toList()) assertBad(changed { first(list).remove(key) }, "without $list.$key")
        }
    }

    @Test fun wrongValuesAreRefused() {
        assertBad(changed { getJSONArray("days").remove(100) }, "a day is missing")
        assertBad(changed { put("days", JSONArray()) }, "no days")
        assertBad(changed { first("days").put("number", getJSONArray("days").getJSONObject(1).getInt("number")) }, "number twice")
        assertBad(changed { first("days").put("number", 367) }, "number too big")
        assertBad(changed { first("days").put("number", "5") }, "number as text")
        assertBad(changed { first("days").put("place", "MOON") }, "unknown place")
        assertBad(changed { put("plans", JSONArray()) }, "no plan")
        assertBad(changed { first("plans").put("maxUnits", 5001) }, "plan too big")
        assertBad(changed { first("entries").put("amountMinor", 10.5) }, "money as decimal")
        assertBad(changed { first("entries").put("dayIndex", 365) }, "entry after the end")
        assertBad(changed { getJSONObject("challenge").put("start", "2026-13-45") }, "wrong date")
        assertBad(changed { getJSONObject("settings").put("country", "XX") }, "unknown country")
        assertBad(changed { getJSONObject("settings").put("reminderMinute", 1440) }, "wrong time")
        assertBad(changed { getJSONObject("goal").put("amountMinor", -1) }, "negative goal")
    }
}
