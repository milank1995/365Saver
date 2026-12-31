package com.saver365.app

import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Day
import com.saver365.app.logic.Entry
import com.saver365.app.logic.Growth
import com.saver365.app.logic.Place
import com.saver365.app.logic.PlanChange
import com.saver365.app.logic.Stats
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the Calendar, Progress and Goal pages show. */
class GrowthTest {
    /** Day numbers 1, 2, 3 ... from 20 January, so an amount is easy to check. */
    private fun challenge(saved: Set<Int>, entries: List<Entry> = emptyList(), length: Int = 40) = Challenge(
        LocalDate.of(2027, 1, 20), List(length) { Day(it + 1, it in saved, if (it in saved) Place.BANK else null) }, listOf(PlanChange(0, 365)), entries, 100,
    )

    @Test fun lineSoFarEndsWithTheTotal() {
        val stats = Stats(challenge(setOf(0, 1, 3)), 5)
        val growth = Growth(stats, wholeYear = false)
        assertEquals(listOf(100L, 300L, 300L, 700L, 700L, 700L), growth.values)
        assertEquals(5, growth.now)
        assertFalse(growth.isEstimate(5))
    }

    @Test fun wholeYearEndsWithTheEstimate() {
        val stats = Stats(challenge(setOf(0, 1, 3)), 5)
        val growth = Growth(stats, wholeYear = true)
        assertEquals(40, growth.values.size)
        assertEquals(stats.saved, growth.values[growth.now])
        assertEquals(stats.estimate, growth.values.last())
        assertTrue(growth.isEstimate(6))
        assertEquals(39, growth.dayAt(39))
        assertEquals(growth.values.sorted(), growth.values)
    }

    @Test fun oneDayStartsFromZero() {
        val growth = Growth(Stats(challenge(setOf(0)), 0), wholeYear = false)
        assertEquals(listOf(0L, 100L), growth.values)
        assertEquals(1, growth.now)
        assertEquals(0, growth.dayAt(1))
    }

    @Test fun nothingSavedShowsThePlan() {
        val stats = Stats(challenge(emptySet()), 3)
        assertTrue(stats.nothingYet)
        val growth = Growth(stats, wholeYear = false)
        assertEquals(stats.total, growth.values.last())
        assertEquals(0, growth.now)
        assertEquals(40, growth.values.size)
        // An extra alone is a saving, and after the last day nothing more can come.
        assertFalse(Stats(challenge(emptySet(), listOf(Entry(1, 0, 500, Place.BANK))), 3).nothingYet)
        assertFalse(Stats(challenge(emptySet()), 40).nothingYet)
    }

    @Test fun lastDaySavedHasNoEstimate() {
        val stats = Stats(challenge((0 until 40).toSet()), 39)
        val growth = Growth(stats, wholeYear = true)
        assertEquals(stats.total, growth.values.last())
        assertEquals(39, growth.now)
    }

    @Test fun monthsOfTheCalendar() {
        val months = Stats(challenge(setOf(0, 1, 12)), 14).calendar
        assertEquals(listOf(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 1)), months.map { it.first })
        // 20 to 31 January are the numbers 1 to 12.
        assertEquals(78_00L, months[0].possible)
        assertEquals(3_00L, months[0].saved)
        assertEquals(2 to 10, months[0].savedDays to months[0].pendingDays)
        assertEquals(1 to 1, months[1].savedDays to months[1].pendingDays)
    }

    @Test fun goalDates() {
        val none = Stats(challenge(emptySet()), 0)
        assertNull(none.daysToGoal(1000))
        // Until something is saved the average of the plan stands in: 820 in 40 days.
        assertEquals(10, none.daysToGoal(205_00, orPlan = true))
        assertEquals(LocalDate.of(2027, 1, 30), none.goalDate(10))
        assertNull(none.goalDate(40))
        // A huge goal must not run over into a date in the past.
        val some = Stats(challenge(setOf(0)), 30)
        assertNull(some.goalDate(some.daysToGoal(999_999_999_900)!!))
    }
}
