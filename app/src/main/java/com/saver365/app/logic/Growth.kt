package com.saver365.app.logic

/**
 * The line on the Progress page, one value for each point.
 * So far: the running total until today. Whole year: the same, and then a straight way to the estimate.
 * With nothing saved yet it is what the whole plan brings, and the dot stands at the start.
 */
class Growth(stats: Stats, wholeYear: Boolean) {
    private val c = stats.challenge
    private val done = stats.cumulative.ifEmpty { listOf(0L) }

    /** One single day is no line yet, so it starts from zero. */
    private val fromZero = !stats.nothingYet && !wholeYear && done.size == 1

    val values: List<Long> = when {
        stats.nothingYet -> c.days.indices.runningFold(0L) { sum, i -> sum + c.amountAt(i) }.drop(1)
        wholeYear -> {
            val left = c.length - done.size
            done + (1..left).map { stats.saved + (stats.estimate - stats.saved) * it / left }
        }
        fromZero -> listOf(0L) + done
        else -> done
    }

    /** Where the dot rests. Everything after it is only an estimate. */
    val now: Int = if (stats.nothingYet) 0 else if (fromZero) 1 else done.size - 1

    fun dayAt(point: Int): Int = if (fromZero) 0 else point
    fun isEstimate(point: Int): Boolean = point > now
}
