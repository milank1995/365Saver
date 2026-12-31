package com.saver365.app

import com.saver365.app.logic.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Which days a new challenge can start on, and what the app expects at the end. */
class StartAndEstimateTest {
    private fun day(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)

    @Test fun defaultStart() {
        assertEquals(day(2026, 6, 10), StartRules.default(day(2026, 6, 10)))
        assertEquals(day(2026, 12, 24), StartRules.default(day(2026, 12, 24)))
        for (d in 25..31) assertEquals(day(2027, 1, 1), StartRules.default(day(2026, 12, d)))
        assertEquals(day(2027, 1, 1), StartRules.default(day(2027, 1, 1)))
        assertEquals(day(2027, 1, 2), StartRules.default(day(2027, 1, 2)))
    }

    @Test fun allowedStarts() {
        val summer = day(2026, 6, 10)
        assertEquals(day(2027, 1, 1), StartRules.latest(summer))
        assertFalse(StartRules.allowed(summer.minusDays(1), summer))
        assertTrue(StartRules.allowed(summer, summer))
        assertTrue(StartRules.allowed(day(2027, 1, 1), summer))
        assertFalse(StartRules.allowed(day(2027, 1, 2), summer))
        // Close to the new year there are still 60 days to choose from.
        assertEquals(day(2027, 3, 1), StartRules.latest(day(2026, 12, 31)))
        assertEquals(day(2027, 3, 2), StartRules.latest(day(2027, 1, 1)))
        var today = day(2026, 1, 1)
        while (today.year < 2029) {
            assertTrue(StartRules.allowed(StartRules.default(today), today))
            assertTrue(StartRules.latest(today) >= today.plusDays(60))
            today = today.plusDays(1)
        }
    }

    @Test fun untilTheEndOfTheYear() {
        assertTrue(StartRules.canEndWithYear(day(2026, 12, 2)))   // 30 days
        assertFalse(StartRules.canEndWithYear(day(2026, 12, 3)))  // 29 days
        assertFalse(StartRules.canEndWithYear(day(2027, 1, 1)))
        assertTrue(StartRules.canEndWithYear(day(2027, 1, 2)))
    }

    private fun challenge(saved: Set<Int>, entries: List<Entry> = emptyList()) = Challenge(
        day(2027, 1, 1),
        Engine.buildOrder(365, 5).mapIndexed { i, n -> Day(n, i in saved, if (i in saved) Place.BANK else null) },
        listOf(PlanChange(0, 365)), entries, 100,
    )

    @Test fun estimateWhenEverythingIsSaved() {
        for (today in listOf(0, 10, 200, 364)) {
            val s = Stats(challenge((0..today).toSet()), today)
            assertEquals(s.total, s.estimate)
        }
        // Extras come on top, once.
        val extra = Stats(challenge((0..10).toSet(), listOf(Entry(1, 3, 12_345, Place.CASH))), 10)
        assertEquals(extra.total + 12_345, extra.estimate)
    }

    @Test fun estimateWithMissedDays() {
        val c = challenge((0..9).filter { it % 2 == 0 }.toSet())
        val s = Stats(c, 10)
        val coming = (10 until 365).sumOf { c.amountAt(it) }
        assertEquals(s.saved + coming / 2, s.estimate)
        // Nothing can come any more after the last day.
        val over = Stats(challenge((0..99).toSet()), 365)
        assertEquals(over.saved, over.estimate)
    }

    @Test fun estimateIsNeverBelowWhatIsSaved() {
        for (saved in listOf(emptySet(), setOf(0), setOf(3), (0..50).toSet(), (0..200 step 7).toSet())) {
            for (today in listOf(-5, 0, 1, 51, 200, 364, 365, 500)) {
                for (extra in listOf(0L, 900_000L, 9_000_000L)) {
                    val s = Stats(challenge(saved, if (extra > 0) listOf(Entry(1, 0, extra, Place.BANK)) else emptyList()), today)
                    assertTrue("$today $extra", s.estimate >= s.saved)
                }
            }
        }
    }

    @Test fun averagesAreWholeRupees() {
        assertEquals("₹5,566", Money(Countries.byCode("IN")).rounded(556_625))
        assertEquals("$56", Money(Countries.byCode("US")).rounded(5_566))
        assertEquals("¥66", Money(Countries.byCode("JP")).rounded(66))
    }
}
