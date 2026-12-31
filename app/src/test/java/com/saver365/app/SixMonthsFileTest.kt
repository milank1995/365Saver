package com.saver365.app

import com.saver365.app.data.*
import com.saver365.app.logic.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * `test-data/365Saver-test-6-months.json`: made-up savings from 1 July to 29 December 2026, to try the app with much data.
 * To write the file again, run this test with the environment variable WRITE_TEST_DATA=1.
 */
class SixMonthsFileTest {
    private val file = File("../test-data/365Saver-test-6-months.json")
    private val start = LocalDate.of(2026, 7, 1)
    private val today = LocalDate.of(2026, 12, 30)
    private fun index(month: Int, day: Int) = (LocalDate.of(2026, month, day).toEpochDay() - start.toEpochDay()).toInt()

    /** Days that were not saved. Between 31 August and 8 October nothing is missed. */
    private val missed = listOf(5, 12, 13, 27, 38, 47, 61, 99, 108, 117, 118, 119, 131, 145, 152, 163, 174)

    private fun sample(): Backup {
        val places = listOf(Place.UPI, Place.BANK, Place.UPI, Place.CASH, Place.BANK)
        val now = index(12, 30)
        return Backup(
            challenge = ChallengeRow(startEpochDay = start.toEpochDay()),
            days = Engine.buildOrder(365, 20260701).mapIndexed { i, n ->
                val saved = i < now && i !in missed
                // Some missed days were opened but not saved, the others never opened.
                DayRow(i, n, opened = saved || (i in missed && i % 2 == 1), place = if (saved) places[i % places.size].name else null)
            },
            plans = listOf(PlanRow(0, BASE_MAX), PlanRow(index(10, 1), DOUBLE_MAX)),
            entries = listOf(
                EntryRow(1, index(7, 20), 500_00, "UPI"),
                EntryRow(2, index(8, 15), 1_000_00, "BANK"),
                EntryRow(3, index(9, 18), -800_00, "BANK"),
                EntryRow(4, index(10, 24), 750_50, "CASH"),
                EntryRow(5, index(11, 11), -1_200_00, "UPI"),
                EntryRow(6, index(12, 10), 2_000_00, "BANK"),
            ),
            settings = Settings(
                countryCode = "IN", reminderOn = true, reminderAsked = true, place = Place.UPI,
                goalKind = GoalKind.TRIP, goalMinor = 50_000_00, celebrated = setOf("days30", "days100"),
            ),
        )
    }

    init {
        if (System.getenv("WRITE_TEST_DATA") == "1") {
            file.absoluteFile.parentFile?.mkdirs()
            file.writeText(BackupFile.write(sample()))
        }
    }

    private fun challenge(b: Backup) = Challenge(
        LocalDate.ofEpochDay(b.challenge.startEpochDay),
        b.days.map { Day(it.number, it.opened, it.place?.let(Place::valueOf)) },
        b.plans.map { PlanChange(it.fromIndex, it.maxUnits) },
        b.entries.map { Entry(it.id, it.dayIndex, it.amountMinor, Place.valueOf(it.place)) },
        unitMinor = 100,
    )

    @Test fun fileCanBeRestored() {
        assertTrue(file.length() in 1..BackupFile.MAX_BYTES.toLong())
        assertEquals(sample(), BackupFile.read(file.readText()))
    }

    @Test fun fileHoldsWhatItShould() {
        val c = challenge(BackupFile.read(file.readText()))
        val now = c.indexOf(today)
        assertEquals((1..365).toList(), c.days.map { it.number }.sorted())
        assertEquals(LocalDate.of(2027, 6, 30), c.end)
        assertTrue(c.days.drop(now).none { it.opened || it.saved })
        assertEquals(setOf(Place.BANK, Place.UPI, Place.CASH), c.days.mapNotNull { it.place }.toSet())
        assertEquals(365, c.planAt(c.indexOf(LocalDate.of(2026, 9, 30))))
        assertEquals(730, c.planAt(c.indexOf(LocalDate.of(2026, 10, 1))))

        assertEquals(4, c.entries.count { it.amountMinor > 0 })
        assertEquals(2, c.entries.count { it.amountMinor < 0 })
        assertEquals(6, c.entries.map { c.dateAt(it.dayIndex).month }.toSet().size)
        // No place goes below zero on any day.
        for (i in 0 until now) {
            val soFar = c.copy(days = c.days.mapIndexed { n, d -> if (n <= i) d else d.copy(place = null) }, entries = c.entries.filter { it.dayIndex <= i })
            assertTrue("day $i", soFar.balances().values.all { it >= 0 })
        }
    }

    /** What the app must show on 30 December 2026, before that day is opened. */
    @Test fun figuresAfterRestoring() {
        val c = challenge(BackupFile.read(file.readText()))
        val s = Stats(c, c.indexOf(today))
        assertEquals(47_492_50, s.saved)
        assertEquals(1_16_641_00, s.total)
        assertEquals(165, s.savedIndices.size)
        assertEquals(17, s.pending.size)
        assertEquals(4_913_00, s.pendingAmount)
        assertEquals(37, s.bestStreak)
        assertEquals(7, s.streak)
        assertEquals(90, s.consistency)
        assertEquals(mapOf(Place.BANK to 20_200_00L, Place.UPI to 19_672_00L, Place.CASH to 7_620_50L), c.balances())
    }
}
