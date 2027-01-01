package com.saver365.app.logic

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

enum class Grouping { COMMA, INDIAN, DOT }

/**
 * All money is kept in minor units (paise, cents) as Long, never as a decimal number.
 * [unitMinor] is what day number 1 is worth: 1 rupee in India, 1 cent in the USA.
 */
data class Country(
    val code: String,
    val name: String,
    val symbol: String,
    val unitMinor: Long,
    val decimals: Int = 2,
    val grouping: Grouping = Grouping.COMMA,
) {
    val minorPerMajor: Long get() = if (decimals == 0) 1L else 100L

    fun displayName(locale: Locale): String =
        if (locale.language == "hi") Locale.Builder().setRegion(code).build().getDisplayCountry(locale) else name
}

object Countries {
    val all = listOf(
        Country("IN", "India", "₹", 100, grouping = Grouping.INDIAN),
        Country("US", "United States", "$", 1),
        Country("GB", "United Kingdom", "£", 1),
        Country("AE", "UAE", "AED", 10),
        Country("CA", "Canada", "C$", 1),
        Country("AU", "Australia", "A$", 1),
        Country("SG", "Singapore", "S$", 1),
        Country("NP", "Nepal", "Rs", 100, grouping = Grouping.INDIAN),
        Country("BD", "Bangladesh", "৳", 100, grouping = Grouping.INDIAN),
        Country("LK", "Sri Lanka", "Rs", 100),
        Country("PK", "Pakistan", "Rs", 100),
        Country("SA", "Saudi Arabia", "SAR", 10),
        Country("MY", "Malaysia", "RM", 10),
        Country("PH", "Philippines", "₱", 100),
        Country("ID", "Indonesia", "Rp", 100, decimals = 0, grouping = Grouping.DOT),
        Country("DE", "Germany", "€", 1),
        Country("FR", "France", "€", 1),
        Country("ZA", "South Africa", "R", 10),
        Country("JP", "Japan", "¥", 10, decimals = 0),
    )

    fun byCode(code: String?): Country = all.firstOrNull { it.code == code } ?: all.first()
}

class Money(val country: Country) {
    /** Plain number, for example 1,33,590 or 3.65. */
    fun number(minor: Long): String {
        val per = country.minorPerMajor
        val rest = minor % per
        val whole = group((minor / per).toString())
        val point = if (country.grouping == Grouping.DOT) "," else "."
        return if (rest == 0L) whole else whole + point + rest.toString().padStart(2, '0')
    }

    /** Written by hand so that 1,33,590 looks the same on every phone. */
    private fun group(digits: String): String {
        if (digits.length <= 3) return digits
        val head = digits.dropLast(3)
        val step = if (country.grouping == Grouping.INDIAN) 2 else 3
        val mark = if (country.grouping == Grouping.DOT) "." else ","
        return head.reversed().chunked(step).joinToString(mark).reversed() + mark + digits.takeLast(3)
    }

    fun text(minor: Long): String {
        val space = if (country.symbol.last().isLetter()) "\u00A0" else ""
        return (if (minor < 0) "−" else "") + country.symbol + space + number(abs(minor))
    }

    /**
     * For headlines: whole rupees where day number 1 is worth at least 1. What is saved is rounded down and what is still
     * missing is rounded [up], so it never looks like more than it is. Everything else shows the exact amount.
     */
    fun headline(minor: Long, up: Boolean = false): String {
        val per = country.minorPerMajor
        if (country.unitMinor < per) return text(minor)
        return text((if (up) Math.floorDiv(minor + per - 1, per) else Math.floorDiv(minor, per)) * per)
    }

    /** For an average, which is not an exact figure anyway: whole rupees or dollars. */
    fun rounded(minor: Long): String = text((minor + country.minorPerMajor / 2) / country.minorPerMajor * country.minorPerMajor)

    fun units(units: Long): String = text(units * country.unitMinor)

    /** Reads what the user typed. Returns null when it is not a valid positive amount. */
    fun parse(input: String): Long? {
        val s = input.trim()
        val pattern = if (country.decimals == 0) Regex("""\d{1,10}""") else Regex("""\d{1,10}([.,]\d{1,2})?""")
        if (!pattern.matches(s)) return null
        val minor = BigDecimal(s.replace(',', '.')).multiply(BigDecimal(country.minorPerMajor))
            .setScale(0, RoundingMode.HALF_UP).toLong()
        return minor.takeIf { it > 0 }
    }

    /**
     * How a typed amount looks while it is typed: 4,500 or 1,00,000. Only the picture changes, [parse] still gets what was typed.
     * What is no amount is shown as it is.
     */
    fun typed(input: String): TypedAmount {
        val parts = Regex("""(\d+)([.,]\d{0,2})?""").matchEntire(input)
        val rest = parts?.groupValues?.get(2).orEmpty()
        if (parts == null || (country.decimals == 0 && rest.isNotEmpty())) return TypedAmount(input, IntArray(input.length + 1) { it })
        val whole = parts.groupValues[1]
        val shown = group(whole) + if (rest.isEmpty()) "" else (if (country.grouping == Grouping.DOT) "," else ".") + rest.drop(1)
        val marks = group(whole).withIndex().filter { it.value.isDigit() }.map { it.index }
        val end = group(whole).length
        return TypedAmount(shown, IntArray(input.length + 1) { if (it < marks.size) marks[it] else end + it - marks.size })
    }

    /** For an input field: no symbol and no grouping. */
    fun input(minor: Long): String =
        BigDecimal(minor).divide(BigDecimal(country.minorPerMajor)).stripTrailingZeros().toPlainString()
}

/** [text] is shown. [places] says for each typed character, and for the end, where it stands in it. */
class TypedAmount(val text: String, private val places: IntArray) {
    fun toShown(cursor: Int): Int = places[cursor.coerceIn(places.indices)]
    fun toTyped(cursor: Int): Int = (0 until places.size - 1).count { places[it] < cursor }
}

/**
 * Rescales amounts that belong together. The running sums are rounded, not the single amounts,
 * so the total stays right and a withdrawal can never become bigger than what was there.
 */
fun rescaleAll(amounts: List<Long>, from: Country, to: Country): List<Long> {
    var sum = 0L
    return amounts.map { minor ->
        val before = rescale(sum, from, to)
        sum += minor
        rescale(sum, from, to) - before
    }
}

/** Keeps extras and the goal on the same scale when the country changes. */
fun rescale(minor: Long, from: Country, to: Country): Long =
    BigDecimal(minor).multiply(BigDecimal(to.unitMinor))
        .divide(BigDecimal(from.unitMinor), 0, RoundingMode.HALF_UP).toLong()
