package com.saver365.app

import com.saver365.app.logic.*
import com.saver365.app.ui.PlanChoice
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class OwnPlanTest {
    private val india = Money(Countries.byCode("IN"))
    private val order = Engine.buildOrder(365, 5)
    private fun challenge(vararg plans: PlanChange) = Challenge(LocalDate.of(2027, 1, 1), order.map { Day(it) }, plans.toList(), emptyList(), 100)

    @Test fun theOwnAmountStaysWhenAnotherPlanIsTapped() {
        val own = PlanChoice(null, "4500")
        val light = own.copy(standard = LIGHT_MAX)
        assertEquals(LIGHT_MAX, light.maxUnits(india))
        assertEquals(4500, light.customUnits(india))
        assertEquals(own, light.copy(standard = null))
    }

    @Test fun theOwnPlanOfARunningChallengeIsFoundAgain() {
        assertEquals(500, challenge(PlanChange(0, 500)).ownPlan(3, 0))
        assertEquals("the kept one while a standard plan counts", 700, challenge(PlanChange(0, 500), PlanChange(2, 365)).ownPlan(10, 700))
        assertEquals("from the plans of the challenge, for who updates the app", 500, challenge(PlanChange(0, 500), PlanChange(2, 365)).ownPlan(10, 0))
        assertEquals("what counts wins", 900, challenge(PlanChange(0, 900)).ownPlan(10, 700))
        assertNull("a new challenge has none", challenge(PlanChange(0, 365)).ownPlan(0, 0))
        assertEquals(PlanChoice(LIGHT_MAX, "500"), PlanChoice.of(LIGHT_MAX, 500, india))
        assertEquals(PlanChoice(null, "500"), PlanChoice.of(500, 500, india))
        assertEquals(PlanChoice(BASE_MAX, ""), PlanChoice.of(BASE_MAX, null, india))
    }

    @Test fun anotherCountryKeepsThePlan() {
        for (country in Countries.all) {
            val there = Money(country)
            val moved = PlanChoice(LIGHT_MAX, "4500").moved(india, there)
            assertEquals(country.code, 4500, moved.customUnits(there))
            assertEquals(country.code, PlanChoice(LIGHT_MAX, "4500"), moved.moved(there, india))
        }
        assertEquals(PlanChoice(), PlanChoice().moved(india, Money(Countries.byCode("US"))))
    }

    @Test fun theFiguresOfAnOwnPlan() {
        val new = Challenge.figures(order, 500, 100)
        assertEquals(order.sumOf { Engine.amount(it, 500) * 100 }, new.total)
        assertEquals(new.total / 12, new.monthly)
        // In a running challenge the past keeps its amounts.
        val c = challenge(PlanChange(0, 365))
        val later = c.figuresAfter(99, 500)
        assertEquals((0..99).sumOf { c.amountAt(it) } + (100..364).sumOf { Engine.amount(order[it], 500) * 100 }, later.total)
    }
}
