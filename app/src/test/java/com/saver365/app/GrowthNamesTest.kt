package com.saver365.app

import com.saver365.app.data.GoalKind
import com.saver365.app.data.Settings
import com.saver365.app.data.ThemeMode
import com.saver365.app.growth.*
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Day
import com.saver365.app.logic.Place
import com.saver365.app.logic.PlanChange
import com.saver365.app.logic.Stats
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class GrowthNamesTest {
    /** The table in design/GROWTH_SPEC.md, written down a second time on purpose. */
    private val allowed: Map<String, Map<String, Set<String>>> = mapOf(
        "screen_view" to mapOf("screen_name" to Page.entries.map { it.id }.toSet()),
        "button_tap" to mapOf("button" to Tap.entries.map { it.id }.toSet(), "page" to Page.entries.map { it.id }.toSet()),
        "setup_complete" to mapOf("plan" to setOf("light", "classic", "double", "custom"), "start" to setOf("today", "future")),
        "day_opened" to emptyMap(), "first_day_saved" to emptyMap(),
        "day_saved" to mapOf("kind" to setOf("today", "late"), "place" to setOf("bank", "upi", "cash", "other")),
        "day_undone" to emptyMap(),
        "smaller_used" to mapOf("by" to setOf("free", "video")),
        "streak_7" to emptyMap(), "streak_30" to emptyMap(), "streak_100" to emptyMap(), "streak_lost" to emptyMap(),
        "goal_created" to mapOf("kind" to setOf("phone", "trip", "bike", "home", "study", "wedding", "safe", "other")),
        "reminder_set" to mapOf("state" to setOf("on", "off")), "reminder_opened" to emptyMap(),
        "widget_set" to mapOf("state" to setOf("on", "off")),
        "share_sent" to mapOf("mode" to setOf("percent", "amount")),
        "backup_made" to mapOf("type" to setOf("file", "sheet")), "backup_restored" to mapOf("type" to setOf("file", "sheet")),
        "banner_result" to mapOf("result" to setOf("shown", "empty", "error")),
        "offline_blocked" to mapOf("mode" to setOf("medium", "hard")),
        "challenge_complete" to emptyMap(), "challenge_restarted" to emptyMap(),
    )

    private val everyEvent: List<Event> = buildList {
        Page.entries.forEach { page -> add(Event.screenView(page)); Tap.entries.forEach { add(Event.buttonTap(it, page)) } }
        PlanName.entries.forEach { plan -> StartName.entries.forEach { add(Event.setupComplete(plan, it)) } }
        DayKind.entries.forEach { kind -> PlaceName.entries.forEach { add(Event.daySaved(kind, it)) } }
        SmallerBy.entries.forEach { add(Event.smallerUsed(it)) }
        GoalName.entries.forEach { add(Event.goalCreated(it)) }
        OnOffName.entries.forEach { add(Event.reminderSet(it)); add(Event.widgetSet(it)) }
        ShareMode.entries.forEach { add(Event.shareSent(it)) }
        BannerResult.entries.forEach { add(Event.bannerResult(it)) }
        StrictMode.entries.forEach { add(Event.offlineBlocked(it)) }
        FileKind.entries.forEach { add(Event.backupMade(it)); add(Event.backupRestored(it)) }
        addAll(
            listOf(
                Event.dayOpened, Event.firstDaySaved, Event.dayUndone, Event.streak7, Event.streak30, Event.streak100, Event.streakLost,
                Event.reminderOpened, Event.challengeComplete, Event.challengeRestarted,
            ),
        )
    }

    @Test fun everyValueComesFromAFixedList() {
        for (event in everyEvent) {
            val params = allowed[event.name] ?: return fail("Unknown event ${event.name}")
            assertEquals(event.name, params.keys, event.params.keys)
            event.params.forEach { (key, value) -> assertTrue("$event", value.id in params.getValue(key)) }
        }
        assertEquals("An event is missing here", allowed.keys, everyEvent.map { it.name }.toSet())
    }

    @Test fun namesAreFixedEnglishWordsWithoutNumbers() {
        val ids = listOf(
            Page.entries, Tap.entries, PlanName.entries, StartName.entries, DayKind.entries, SmallerBy.entries, OnOffName.entries,
            ShareMode.entries, FileKind.entries, LanguageName.entries, BannerResult.entries, StrictMode.entries, PlaceName.entries, GoalName.entries, ThemeName.entries,
        )
        ids.forEach { list ->
            list.forEach { assertTrue(it.id, it.id.matches(Regex("[a-z]+(_[a-z]+)*")) && it.id.length <= 36) }
            assertEquals("The same name twice", list.size, list.map { it.id }.toSet().size)
        }
        everyEvent.forEach { assertTrue(it.name.length <= 40) }
        assertEquals(setOf("app_language", "plan", "theme"), UserProperty.entries.map { it.id }.toSet())
    }

    @Test fun anOwnMaximumIsOnlyCalledCustom() {
        assertEquals(listOf(PlanName.LIGHT, PlanName.CLASSIC, PlanName.DOUBLE, PlanName.CUSTOM, PlanName.CUSTOM), listOf(183, 365, 730, 1234, null).map(PlanName::of))
        Place.entries.forEach { assertEquals(it.name.lowercase(), PlaceName.of(it).id) }
        GoalKind.entries.forEach { assertEquals(it.name.lowercase(), GoalName.of(it).id) }
        ThemeMode.entries.forEach { assertEquals(it.name.lowercase(), ThemeName.of(it).id) }
    }

    /** Every button has to go through Taps.kt, and only growth/ may know Firebase. */
    @Test fun noButtonGoesPastTheSharedOne() {
        val raw = Regex("""\.(clickable|combinedClickable|selectable|toggleable|triStateToggleable)\(|(?<!\w)(Button|TextButton|IconButton|OutlinedButton|RadioButton|Switch|Checkbox)\(""")
        val code = File("src/main/java/com/saver365/app").walk().filter { it.extension == "kt" }.toList()
        assertTrue(code.size > 20)
        code.filter { it.parentFile!!.name == "ui" && it.name != "Taps.kt" }.forEach { file ->
            val lines = file.readLines()
            lines.forEachIndexed { n, line ->
                if (raw.containsMatchIn(line)) assertTrue("${file.name}:${n + 1} $line", "reported(" in line || "reported(" in lines[n + 1])
            }
        }
        code.filter { it.parentFile!!.name != "growth" }.forEach { assertFalse(it.name, "com.google.firebase" in it.readText()) }
    }

    @Test fun usageDataIsOffByDefaultWhereItHasToBe() {
        val new = Settings()
        listOf("DE", "FR", "GB", "CH", "NO", "IS", "LI", "IE", "de").forEach { assertFalse(it, sharesUsage(new, it)) }
        listOf("IN", "US", "AE", "").forEach { assertTrue(it, sharesUsage(new, it)) }
        // The country picked in the app counts as well.
        assertFalse(sharesUsage(new.copy(countryCode = "DE"), "IN"))
        assertFalse(sharesUsage(new.copy(countryCode = "IN"), "DE"))
        // What the user chose wins.
        assertTrue(sharesUsage(new.copy(countryCode = "DE", shareUsage = true), "DE"))
        assertFalse(sharesUsage(new.copy(countryCode = "IN", shareUsage = false), "IN"))
    }

    @Test fun switchesHaveTheirDefaultsWithoutInternet() {
        val values = NoGrowth().values
        assertFalse(values.ads.adsEnabled || values.ads.appOpenEnabled || values.ads.splash.enabled || values.strict.enabled || values.announcement.active)
    }

    private fun stats(today: Int, length: Int = 200, saved: (Int) -> Boolean) = Stats(
        Challenge(LocalDate.of(2026, 1, 1), List(length) { Day(it + 1, opened = saved(it), place = if (saved(it)) Place.BANK else null) }, listOf(PlanChange(0, 365)), emptyList(), 100),
        today,
    )

    @Test fun milestonesAreReportedOnce() {
        fun names(s: Stats, index: Int, counted: Set<String> = emptySet()) = newMilestones(s, index, counted).map { it.second.name }
        assertEquals(listOf("first_day_saved"), names(stats(0) { it == 0 }, 0))
        assertEquals(emptyList<String>(), names(stats(0) { it == 0 }, 0, setOf("first_day")))
        assertEquals(emptyList<String>(), names(stats(5) { it <= 5 }, 5, setOf("first_day")))
        assertEquals(listOf("streak_7"), names(stats(6) { it <= 6 }, 6, setOf("first_day")))
        assertEquals(listOf("streak_30"), names(stats(29) { it <= 29 }, 29, setOf("streak_7")))
        assertEquals(listOf("streak_100"), names(stats(99) { it <= 99 }, 99, setOf("streak_7", "streak_30")))
        assertEquals(listOf("challenge_complete"), names(stats(4, 5) { it > 2 }, 4))
        assertEquals(setOf("streak_7"), marksForNewChallenge(setOf("streak_7", "complete")))
    }

    @Test fun aLostStreakIsTheFirstMissedDayAfterThreeOrMore() {
        assertNull(lostStreakAt(stats(0) { false }))
        assertNull("still running, today is not over", lostStreakAt(stats(5) { it < 5 }))
        assertEquals(4, lostStreakAt(stats(5) { it < 4 }))
        assertEquals(4, lostStreakAt(stats(9) { it < 4 }))
        assertEquals("a new streak has begun", 4, lostStreakAt(stats(9) { it != 4 && it < 9 }))
        assertNull("only two days", lostStreakAt(stats(3) { it < 2 }))
        assertNull(lostStreakAt(stats(6) { false }))
        assertEquals("after the end", 4, lostStreakAt(stats(300, 5) { it < 4 }) ?: 4)
    }
}
