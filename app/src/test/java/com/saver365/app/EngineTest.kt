package com.saver365.app

import com.saver365.app.logic.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class EngineTest {
    private val jan1 = LocalDate.of(2027, 1, 1)

    private fun challenge(length: Int = 365, savedDays: Set<Int> = emptySet(), plan: Int = 365, unit: Long = 100, seed: Long = 7) =
        Challenge(
            jan1,
            Engine.buildOrder(length, seed).mapIndexed { i, n -> Day(n, i in savedDays, if (i in savedDays) Place.BANK else null) },
            listOf(PlanChange(0, plan)), emptyList(), unit,
        )

    @Test fun everyNumberComesOnce() {
        for (seed in 0L..200L) {
            assertEquals((1..365).toList(), Engine.buildOrder(365, seed).sorted())
            assertEquals((1..366).toList(), Engine.buildOrder(366, seed).sorted())
        }
    }

    @Test fun firstWeekIsLight() {
        for (seed in 0L..200L) assertTrue(Engine.buildOrder(365, seed).take(7).all { it <= 100 })
    }

    @Test fun monthsAreBalanced() {
        for (seed in 0L..200L) {
            val order = Engine.buildOrder(365, seed)
            for (m in 0 until 12) assertTrue(order.subList(m * 30, m * 30 + 30).sum() in 4000..6900)
        }
    }

    @Test fun shortChallengesWork() {
        for (length in 1..365) {
            val order = Engine.buildOrder(length, length.toLong())
            assertEquals(length, order.size)
            assertEquals(length, order.toSet().size)
            assertTrue(order.all { it in 1..365 })
        }
        assertEquals(184, Engine.lengthOf(LocalDate.of(2027, 7, 1), true))
        assertEquals(365, Engine.lengthOf(LocalDate.of(2027, 7, 1), false))
        assertEquals(366, Engine.lengthOf(LocalDate.of(2028, 1, 1), true))
    }

    @Test fun yearTotals() {
        fun total(plan: Int, unit: Long = 100) = Challenge.figures((1..365).toList(), plan, unit).total
        assertEquals(6_679_500L, total(365))        // Rs 66,795
        assertEquals(3_348_900L, total(183))        // Rs 33,489
        assertEquals(13_359_000L, total(730))       // Rs 1,33,590
        assertEquals(9_150_000L, total(500))        // Rs 91,500
        assertEquals(66_795L, total(365, unit = 1)) // $667.95
    }

    @Test fun amounts() {
        assertEquals(26L, Engine.amount(26, 365))
        assertEquals(13L, Engine.amount(26, 183))
        assertEquals(82L, Engine.amount(163, 183))
        assertEquals(1L, Engine.amount(1, 10))
        assertEquals(LocalDate.of(2027, 9, 18), Engine.dateOf(261, 365))
        assertEquals(LocalDate.of(2028, 12, 31), Engine.dateOf(366, 366))
    }

    @Test fun planChangeKeepsThePast() {
        val c = challenge(savedDays = (0..9).toSet())
        val before = Stats(c, 10).fromDays
        val after = c.copy(plans = c.plans + PlanChange(11, 183))
        assertEquals(before, Stats(after, 10).fromDays)
        assertEquals(c.amountAt(10), after.amountAt(10))
        assertEquals(c.figuresAfter(10, 183).total, Stats(after, 10).total)
    }

    @Test fun streaksAndPending() {
        val s = Stats(challenge(savedDays = setOf(0, 1, 2, 4, 5)), 6)
        assertEquals(2, s.streak); assertEquals(3, s.bestStreak)
        assertEquals(listOf(3), s.pending); assertEquals(6, s.daysSoFar); assertEquals(83, s.consistency)
        assertEquals(s.fromDays, s.cumulative.last())
    }

    @Test fun extrasAndWithdrawals() {
        val c = challenge(savedDays = setOf(0, 1)).copy(entries = listOf(Entry(1, 1, 50_000, Place.UPI), Entry(2, 1, -20_000, Place.UPI)))
        val s = Stats(c, 1)
        assertEquals(s.fromDays + 30_000, s.saved)
        assertEquals(30_000L, c.balances()[Place.UPI])
        assertEquals(s.saved, s.cumulative.last())
        assertEquals(s.saved, s.months.sumOf { it.second })
    }

    @Test fun edgesDoNotCrash() {
        for (today in listOf(-5, -1, 0, 364, 365, 500)) {
            val s = Stats(challenge(), today)
            assertEquals(0L, s.saved); assertNull(s.daysToGoal(100)); assertNull(s.reachedOn(100))
            assertEquals(0, s.streak)
        }
        val done = Stats(challenge(savedDays = (0..364).toSet()), 365)
        assertEquals(365, done.streak); assertEquals(100, done.consistency); assertEquals(done.total, done.saved)
        assertEquals(1f, done.progress)
    }

    @Test fun lighterPlanHint() {
        assertTrue(Stats(challenge(), 7).needsLighterPlan)
        assertFalse(Stats(challenge(), 6).needsLighterPlan)
        assertFalse(Stats(challenge(plan = 183), 20).needsLighterPlan)
        assertFalse(Stats(challenge(savedDays = setOf(14)), 20).needsLighterPlan)
    }

    @Test fun goal() {
        val s = Stats(challenge(savedDays = (0..9).toSet()), 9)
        assertEquals(0, s.daysToGoal(s.saved)); assertEquals(9, s.reachedOn(s.saved))
        assertTrue(s.daysToGoal(1_000_000, 5000)!! < s.daysToGoal(1_000_000)!!)
    }

    @Test fun money() {
        val inr = Money(Countries.byCode("IN")); val usd = Money(Countries.byCode("US"))
        assertEquals("₹1,33,590", inr.text(13_359_000)); assertEquals("₹26", inr.units(26))
        assertEquals("$3.65", usd.units(365)); assertEquals("$667.95", usd.units(66_795)); assertEquals("−$2", usd.text(-200))
        assertEquals("AED\u00A036.50", Money(Countries.byCode("AE")).units(365))
        assertEquals("Rp\u00A036.500", Money(Countries.byCode("ID")).units(365))
        assertEquals(1050L, usd.parse("10.5")); assertNull(usd.parse("abc")); assertNull(usd.parse("0")); assertNull(usd.parse("-5"))
        assertNull(Money(Countries.byCode("JP")).parse("10.5"))
        assertEquals("₹99", inr.units(99)); assertEquals("₹1,00,00,000", inr.units(10_000_000)); assertEquals("$1,335.90", usd.text(133_590)); assertEquals("$1,000,000", usd.text(100_000_000))
        assertEquals("20000", inr.input(2_000_000)); assertEquals("10.5", usd.input(1050))
        assertEquals(20_000L, rescale(2_000_000, Countries.byCode("IN"), Countries.byCode("US")))
    }

    @Test fun csv() {
        val c = challenge(savedDays = setOf(0)).copy(entries = listOf(Entry(1, 0, -5_050, Place.CASH)))
        val lines = Csv.of(c, Money(Countries.byCode("IN"))).trim().split("\r\n")
        assertEquals(3, lines.size)
        assertEquals("2027-01-01,Day,${c.days[0].number},${c.days[0].number},Saved,BANK", lines[1])
        assertEquals("2027-01-01,Withdrawal,,-50.5,,CASH", lines[2])
    }

    @Test fun smallerDays() {
        val c = challenge()
        assertTrue(c.smallerDays(0).all { c.amountAt(it) < c.amountAt(0) })
        assertTrue(c.smallerDays(364).isEmpty())
    }
}
