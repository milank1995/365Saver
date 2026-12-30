package com.saver365.app.logic

/** The whole record as a table that Excel and Google Sheets can open. */
object Csv {
    fun of(c: Challenge, money: Money): String = buildString {
        append('\uFEFF') // Lets Excel read the file as UTF-8.
        append("Date,Type,Day number,Amount (${money.country.symbol}),Status,Kept in\r\n")
        c.days.forEachIndexed { i, day ->
            // Days that were not opened yet stay a surprise.
            if (day.opened || day.saved) {
                val status = if (day.saved) "Saved" else "Pending"
                append("${c.dateAt(i)},Day,${day.number},${money.input(c.amountAt(i))},$status,${day.place?.name.orEmpty()}\r\n")
            }
        }
        c.entries.forEach {
            val type = if (it.amountMinor < 0) "Withdrawal" else "Extra"
            append("${c.dateAt(it.dayIndex)},$type,,${money.input(it.amountMinor)},,${it.place.name}\r\n")
        }
    }
}
