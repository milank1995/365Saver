package com.saver365.app.logic

/** More than this is a slip of the finger, and no sum can get too big. */
private const val MOST_UNITS = 1_000_000_000L

/** What one tap on minus or plus changes, in units: 1 up to 20, 5 up to 100, 10 up to 1000, then one more zero each time. */
private fun stepFor(units: Long): Long {
    if (units <= 20) return 1
    if (units <= 100) return 5
    var step = 10L
    while (units > step * 100) step *= 10
    return step
}

/** The next round amount above or below [minor]. Never less than one unit. */
fun nextAmount(minor: Long, up: Boolean, unitMinor: Long): Long {
    // 96.50 lies between 96 and 97. Going down, its step is that of the numbers below it.
    val next = if (up) {
        val whole = minor / unitMinor
        val step = stepFor(whole + 1)
        (whole / step + 1) * step
    } else {
        val whole = (minor + unitMinor - 1) / unitMinor - 1
        val step = stepFor(whole)
        whole / step * step
    }
    return next.coerceIn(1, MOST_UNITS) * unitMinor
}
