package com.saver365.app

import com.saver365.app.logic.*
import com.saver365.app.ui.percentText
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Dates at the edges, a phone date that was changed, and totals after every kind of change. */
class DateAndMoneyTest {
    private fun challenge(start: LocalDate, thisYearOnly: Boolean = false, saved: Set<Int> = emptySet(), unit: Long = 100) = Challenge(
        start,
        Engine.buildOrder(Engine.lengthOf(start, thisYearOnly), 11).mapIndexed { i, n -> Day(n, i in saved, if (i in saved) Place.BANK else null) },
        listOf(PlanChange(0, 365)), emptyList(), unit,
    )

    @Test fun leapYears() {
        val whole = challenge(LocalDate.of(2028, 1, 1), thisYearOnly = true)
        assertEquals(366, whole.length)
        assertEquals(LocalDate.of(2028, 12, 31), whole.end)
        assertEquals(LocalDate.of(2028, 2, 29), whole.dateAt(59))
        assertEquals(LocalDate.of(2028, 2, 29), Engine.dateOf(60, 366))
        assertEquals(LocalDate.of(2027, 3, 1), Engine.dateOf(60, 365))

        val leapStart = challenge(LocalDate.of(2028, 2, 29))
        assertEquals(LocalDate.of(2029, 2, 27), leapStart.end)
        assertEquals(1, leapStart.indexOf(LocalDate.of(2028, 3, 1)))
        assertEquals(307, challenge(LocalDate.of(2028, 2, 29), thisYearOnly = true).length)

        val across = challenge(LocalDate.of(2027, 7, 1))
        assertEquals(LocalDate.of(2028, 6, 29), across.end)
        assertEquals(across.indexOf(LocalDate.of(2028, 2, 29)) + 1, across.indexOf(LocalDate.of(2028, 3, 1)))
        for (i in 0 until across.length) assertEquals(i, across.indexOf(across.dateAt(i)))
    }

    @Test fun lastDayAndAfter() {
        val c = challenge(LocalDate.of(2027, 1, 1), saved = (0..363).toSet())
        val last = Stats(c, 364)
        assertEquals(364, last.streak); assertEquals(100, last.consistency); assertTrue(last.pending.isEmpty())
        for (today in listOf(365, 366, 900)) {
            val after = Stats(c, today)
            assertEquals(listOf(364), after.pending); assertEquals(0, after.streak); assertEquals(99, after.consistency)
            assertEquals(364, after.bestStreak); assertEquals(last.saved, after.saved)
        }
        assertEquals(1, challenge(LocalDate.of(2027, 12, 31), thisYearOnly = true).length)
    }

    @Test fun settingTheDateBackKeepsTheFigures() {
        val c = challenge(LocalDate.of(2027, 1, 1), saved = (0..9).toSet()).copy(entries = listOf(Entry(1, 9, 5_000, Place.CASH)))
        val right = Stats(c, 9)
        for (today in listOf(8, 3, 0, -1, -400)) {
            val s = Stats(c, today)
            assertEquals(right.saved, s.saved); assertEquals(100, s.consistency)
            assertEquals(10, s.streak); assertEquals(10, s.bestStreak)
            assertEquals(right.estimate, s.estimate)
            assertEquals(s.saved, s.cumulative.last()); assertEquals(s.saved, s.months.sumOf { it.second })
            assertTrue(s.pending.isEmpty())
        }
    }

    @Test fun planChangeWithTheDateSetBackKeepsWhatWasSaved() {
        val c = challenge(LocalDate.of(2027, 1, 1), saved = (0..9).toSet())
        val from = c.lastFixed(4) + 1
        assertEquals(10, from)
        val changed = c.copy(plans = c.plans + PlanChange(from, 730))
        assertEquals(Stats(c, 4).saved, Stats(changed, 4).saved)
        assertEquals(c.figuresAfter(4, 730).total, Stats(changed, 4).total)
        assertEquals(730, changed.nextPlan(4))
        assertEquals(-1, challenge(LocalDate.of(2027, 1, 1)).lastFixed(-3))
    }

    @Test fun totalsAfterEveryChange() {
        var c = challenge(LocalDate.of(2027, 1, 1), saved = setOf(0, 1, 2))
        val days = (0..2).sumOf { c.amountAt(it) }
        c = c.copy(entries = listOf(Entry(1, 1, 123_456, Place.BANK), Entry(2, 2, -50_050, Place.BANK), Entry(3, 2, 9_999, Place.CASH)))
        assertEquals(days + 123_456 - 50_050 + 9_999, Stats(c, 2).saved)
        assertEquals(Stats(c, 2).saved, c.balances().values.sum())
        val changed = c.copy(plans = c.plans + PlanChange(3, 183))
        assertEquals(Stats(c, 2).saved, Stats(changed, 2).saved)
    }

    @Test fun countryChangeKeepsTotals() {
        for (from in Countries.all) for (to in Countries.all) {
            val typed = listOf(1_030L, 1_030L, -2_060L, 30L, 123_456L, -1L)
            val moved = rescaleAll(typed, from, to)
            assertEquals(rescale(typed.sum(), from, to), moved.sum())
            var sum = 0L
            for (m in moved) { sum += m; assertTrue("${from.code} to ${to.code}", sum >= 0) }
        }
        val india = Countries.byCode("IN"); val usa = Countries.byCode("US")
        val whole = listOf(50_000L, -20_000L, 100L)
        assertEquals(whole, rescaleAll(rescaleAll(whole, india, usa), usa, india))
    }

    @Test fun headlinesShowWholeRupees() {
        val india = Money(Countries.byCode("IN"))
        assertEquals("₹48,180", india.headline(4_818_050))
        assertEquals("₹1,820", india.headline(181_950, up = true))
        assertEquals("₹1,820", india.headline(182_000, up = true))
        assertEquals("₹0", india.headline(99))
        assertEquals("₹48,180.50", india.text(4_818_050))
        // One unit is worth less than 1 here, so the cents belong to every amount.
        assertEquals("$3.65", Money(Countries.byCode("US")).headline(365))
        assertEquals("¥3,650", Money(Countries.byCode("JP")).headline(3_650))
        assertEquals("Rp\u00A0500.000", Money(Countries.byCode("ID")).headline(500_000))
    }

    @Test fun aSmallShareIsNotShownAsNothing() {
        assertEquals("0.0%", percentText(0f))
        assertEquals("<0.1%", percentText(.0001f))
        assertEquals("<0.1%", percentText(.00099f))
        assertEquals("0.1%", percentText(.001f))
        assertEquals("15.3%", percentText(.153f))
    }
}
