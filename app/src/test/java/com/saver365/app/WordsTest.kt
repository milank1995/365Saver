package com.saver365.app

import com.saver365.app.logic.*
import com.saver365.app.widget.WidgetTexts
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.time.LocalDate
import javax.xml.parsers.DocumentBuilderFactory

/** The random date behind an amount stays in the code. Nobody gets to see it. */
class WordsTest {
    private val files = listOf("values", "values-hi", "values-b+hi+Latn").associateWith { File("src/main/res/$it/strings.xml") }
    private fun names(file: File): List<String> {
        val all = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement.childNodes
        return (0 until all.length).mapNotNull { all.item(it) as? Element }.filter { it.getAttribute("translatable") != "false" }.map { it.getAttribute("name") }
    }

    /** Names of the texts by their number, so that the widget can be read without Android. */
    private val ids = R.string::class.java.fields.associate { it.getInt(null) to it.name }

    @Test fun theWidgetShowsNoRandomDate() {
        val start = LocalDate.of(2027, 1, 1)
        for (state in 0..3) {
            val days = (365 downTo 1).map { Day(it, opened = state > 0, place = Place.BANK.takeIf { state == 2 }, ownMinor = 77_00L.takeIf { state == 2 }) }
            val c = Challenge(start, days, listOf(PlanChange(0, 365)), emptyList(), 100).takeIf { state < 3 }
            val w = WidgetTexts({ id, args -> (listOf(ids.getValue(id)) + args).joinToString(" ") }, c, Money(Countries.byCode("IN")), start.plusDays(4))
            val amount = listOf("₹ ?", "₹361", "₹77", "₹0")[state]
            assertEquals(amount, w.amount)
            assertEquals(if (state < 3) "today" else "total_saved", w.label)
            assertEquals(if (state < 3) "day_of_challenge 5 365" else "", w.dayLine)
            assertEquals(if (state < 3) "today, $amount" else "open_app", w.todayLine)
        }
    }

    @Test fun everyTextExistsInAllLanguagesAndIsUsed() {
        val lists = files.values.map(::names)
        lists.forEach { assertEquals(it.size, it.toSet().size); assertEquals(lists[0].toSet(), it.toSet()) }
        val code = File("src").walk().filter { it.extension in setOf("kt", "xml") && it.name != "strings.xml" }.joinToString("\n") { it.readText() }
        assertEquals(emptyList<String>(), lists[0].filter { !Regex("""(R\.(string|plurals|array)\.|@string/)$it\b""").containsMatchIn(code) })
    }
}
