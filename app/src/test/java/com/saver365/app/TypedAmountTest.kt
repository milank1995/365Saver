package com.saver365.app

import com.saver365.app.logic.Countries
import com.saver365.app.logic.Money
import com.saver365.app.ui.PlanChoice
import org.junit.Assert.*
import org.junit.Test

/** An amount shows its separators while it is typed. */
class TypedAmountTest {
    private fun money(code: String) = Money(Countries.byCode(code))

    @Test fun theGroupingFollowsTheCountry() {
        fun check(code: String, vararg pairs: Pair<String, String>) = pairs.forEach { (typed, shown) -> assertEquals("$code $typed", shown, money(code).typed(typed).text) }
        check("IN", "" to "", "4" to "4", "450" to "450", "4500" to "4,500", "100000" to "1,00,000", "4500." to "4,500.", "4500.5" to "4,500.5", "4500,50" to "4,500.50")
        check("US", "4500" to "4,500", "1000000.25" to "1,000,000.25", ".5" to ".5")
        check("DE", "4500.5" to "4,500.5") // Like every other amount of this country in the app.
        check("ID", "1000000" to "1.000.000", "500000" to "500.000", "4500.5" to "4500.5")
        // No amount: shown as it was typed.
        check("IN", "4,500" to "4,500", "12a4" to "12a4", "1.2.3" to "1.2.3", "4500.123" to "4500.123")
    }

    @Test fun theCursorStaysBesideItsDigit() {
        for (code in listOf("IN", "US", "ID", "DE")) for (typed in listOf("", "4", "4500", "100000", "1234567", "4500.5", "4500,")) {
            val shown = money(code).typed(typed)
            assertEquals(shown.text.length, shown.toShown(typed.length))
            for (cursor in 0..typed.length) {
                assertEquals("$code $typed $cursor", cursor, shown.toTyped(shown.toShown(cursor)))
                if (cursor < typed.length && typed[cursor].isDigit()) assertEquals(typed[cursor], shown.text[shown.toShown(cursor)])
            }
            // A tap anywhere leads to a place in the typed text, always from left to right.
            val places = (0..shown.text.length).map(shown::toTyped)
            assertEquals(places.sorted(), places)
            assertEquals(0, places.first())
            assertEquals(typed.length, places.last())
        }
    }

    @Test fun deletingAndTypingInTheMiddle() {
        val india = money("IN")
        // 1,00,000 with the cursor behind "1,00": delete one zero, then type 5.
        val cursor = india.typed("100000").toTyped(4)
        assertEquals(3, cursor)
        val deleted = "100000".removeRange(cursor - 1, cursor)
        assertEquals("10,000", india.typed(deleted).text)
        val typed = deleted.substring(0, cursor - 1) + "5" + deleted.substring(cursor - 1)
        assertEquals("1,05,000", india.typed(typed).text)
        assertEquals(1_05_000_00L, india.parse(typed))
    }

    @Test fun theSheetSaysWhatIsWrong() {
        val india = money("IN")
        fun wrong(typed: String) = PlanChoice(null, typed).wrongBy(india)
        listOf("", "abc", "10", "4500", "5000").forEach { assertEquals(it, 0, wrong(it)) }
        listOf("0", "9", "1.50").forEach { assertEquals(it, -1, wrong(it)) }
        listOf("5001", "45000", "99999999999").forEach { assertEquals(it, 1, wrong(it)) }
    }
}
