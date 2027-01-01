package com.saver365.app.logic

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

const val BASE_MAX = 365
const val LIGHT_MAX = 183
const val DOUBLE_MAX = 730
const val CUSTOM_MIN = 10
const val CUSTOM_MAX = 5000

/** Everything else is the user's own plan. */
val STANDARD_PLANS = listOf(LIGHT_MAX, BASE_MAX, DOUBLE_MAX)

/** Creates the challenge. The order is made once and then stored, so it never changes later. */
object Engine {
    fun lengthOf(start: LocalDate, thisYearOnly: Boolean): Int =
        if (thisYearOnly) (LocalDate.of(start.year, 12, 31).toEpochDay() - start.toEpochDay() + 1).toInt() else 365

    /** What a day number is worth, in units, for a plan with this daily maximum. Rounds half up. */
    fun amount(number: Int, maxUnits: Int): Long =
        max(1L, (number.toLong() * maxUnits * 2 + BASE_MAX) / (BASE_MAX * 2L))

    /** The calendar date that a day number stands for. 366 exists only in a leap-year challenge. */
    fun dateOf(number: Int, length: Int): LocalDate =
        LocalDate.ofYearDay(if (length == 366) 2028 else 2027, number)

    /**
     * Every number comes once. Neighbouring numbers go to different months, so no month is very heavy.
     * A shorter challenge still draws from the whole 1..365 range, evenly spread.
     * The first 7 days use only day numbers up to 100.
     */
    fun buildOrder(length: Int, seed: Long): List<Int> {
        val random = Random(seed)
        val full = max(length, BASE_MAX)
        val values = List(length) { k ->
            val lo = (k.toLong() * full / length).toInt() + 1
            val hi = ((k + 1L) * full / length).toInt()
            when {
                k == 0 -> 1
                k == length - 1 -> full
                else -> random.nextInt(lo, hi + 1)
            }
        }
        val blockCount = max(1, (length / 30.0).roundToInt())
        val blocks = List(blockCount) { mutableListOf<Int>() }
        values.chunked(blockCount).forEach { group ->
            val target = (0 until blockCount).shuffled(random)
            group.forEachIndexed { i, value -> blocks[target[i]].add(value) }
        }
        val order = blocks.flatMap { it.shuffled(random) }.toMutableList()
        for (i in 0 until min(7, length)) {
            if (order[i] <= 100) continue
            val light = (7 until length).filter { order[it] <= 100 }
            val pick = (light.filter { it < 30 }.ifEmpty { light }).randomOrNull(random) ?: break
            val moved = order[i]
            order[i] = order[pick]
            order[pick] = moved
        }
        return order
    }
}

/** Which days a new challenge can start on. Never in the past, so that nothing is pending from the first minute. */
object StartRules {
    private const val DAYS_AHEAD = 60L
    private const val WAIT_FOR_NEW_YEAR = 7L

    /** A challenge until 31 December makes sense only when this many days are left. */
    const val SHORTEST = 30

    fun nextNewYear(today: LocalDate): LocalDate = if (today.dayOfYear == 1) today else LocalDate.of(today.year + 1, 1, 1)

    fun latest(today: LocalDate): LocalDate = maxOf(nextNewYear(today), today.plusDays(DAYS_AHEAD))

    /** Today, or 1 January when that is close. */
    fun default(today: LocalDate): LocalDate = nextNewYear(today).takeIf { it <= today.plusDays(WAIT_FOR_NEW_YEAR) } ?: today

    fun allowed(date: LocalDate, today: LocalDate): Boolean = date in today..latest(today)

    /** On 1 January the whole year is the only choice. */
    fun canEndWithYear(start: LocalDate): Boolean = start.dayOfYear != 1 && Engine.lengthOf(start, thisYearOnly = true) >= SHORTEST
}

enum class Place { BANK, UPI, CASH, OTHER }

/** [ownMinor] is what the user really saved, when that was not the amount of the card. Only a saved day has it. */
data class Day(val number: Int, val opened: Boolean = false, val place: Place? = null, val ownMinor: Long? = null) {
    val saved: Boolean get() = place != null
}

data class PlanChange(val fromIndex: Int, val maxUnits: Int)

/** An extra saving (positive) or a withdrawal (negative). */
data class Entry(val id: Long, val dayIndex: Int, val amountMinor: Long, val place: Place)

data class PlanFigures(val min: Long, val max: Long, val total: Long, val monthly: Long)

data class Challenge(
    val start: LocalDate,
    val days: List<Day>,
    val plans: List<PlanChange>,
    val entries: List<Entry>,
    val unitMinor: Long,
) {
    val length: Int get() = days.size
    val end: LocalDate get() = dateAt(length - 1)

    fun dateAt(index: Int): LocalDate = start.plusDays(index.toLong())
    fun indexOf(date: LocalDate): Int = (date.toEpochDay() - start.toEpochDay()).toInt()
    fun planAt(index: Int): Int = plans.filter { it.fromIndex <= index }.maxByOrNull { it.fromIndex }?.maxUnits ?: BASE_MAX

    /** What the card of this day says. */
    fun cardAt(index: Int): Long = Engine.amount(days[index].number, planAt(index)) * unitMinor

    /** What counts for this day: what was really saved, otherwise the amount of the card. Every sum goes through here. */
    fun amountAt(index: Int): Long = days[index].ownMinor ?: cardAt(index)

    /** The smallest and the biggest amount that the plan of a day can bring. */
    fun limitsAt(index: Int): LongRange {
        val plan = planAt(index)
        return Engine.amount(1, plan) * unitMinor..Engine.amount(max(length, BASE_MAX), plan) * unitMinor
    }

    /** So much more than the card and the plan that it may be a slip of the finger. */
    fun isLarge(index: Int, amount: Long): Boolean = amount > limitsAt(index).last && amount > 3 * cardAt(index)

    fun entriesOn(index: Int): Long = entries.filter { it.dayIndex == index }.sumOf { it.amountMinor }

    /** How much is in each place, with extras and withdrawals. */
    fun balances(): Map<Place, Long> {
        val result = mutableMapOf<Place, Long>()
        days.forEachIndexed { i, day -> day.place?.let { result[it] = (result[it] ?: 0L) + amountAt(i) } }
        entries.forEach { result[it.place] = (result[it.place] ?: 0L) + it.amountMinor }
        return result
    }

    /** The last day whose amount is settled. Later than [today] only when the phone's date was set back after a saving. */
    fun lastFixed(today: Int): Int = max(today, days.indexOfLast { it.opened || it.saved })

    /** The plan that counts from the next free day on. */
    fun nextPlan(today: Int): Int = planAt(max(0, lastFixed(today) + 1))

    /** The own plan of this challenge, also after a change to a standard one: the one that counts, else the [kept] one, else the last one it had. */
    fun ownPlan(today: Int, kept: Int): Int? {
        val now = nextPlan(today)
        return now.takeIf { it !in STANDARD_PLANS } ?: kept.takeIf { it > 0 } ?: plans.sortedBy { it.fromIndex }.lastOrNull { it.maxUnits !in STANDARD_PLANS }?.maxUnits
    }

    /** Figures if this plan starts on the next free day after [now]. */
    fun figuresAfter(now: Int, maxUnits: Int): PlanFigures {
        val today = lastFixed(now)
        val future = (max(0, today + 1) until length).map { Engine.amount(days[it].number, maxUnits) * unitMinor }
        val past = (0..min(today, length - 1)).sumOf { amountAt(it) }
        return figures(future, past)
    }

    companion object {
        fun figures(order: List<Int>, maxUnits: Int, unitMinor: Long): PlanFigures =
            figures(order.map { Engine.amount(it, maxUnits) * unitMinor }, 0L)

        private fun figures(amounts: List<Long>, past: Long): PlanFigures {
            val sum = amounts.sum()
            return PlanFigures(
                min = amounts.minOrNull() ?: 0L,
                max = amounts.maxOrNull() ?: 0L,
                total = past + sum,
                monthly = if (amounts.isEmpty()) 0L else sum * 365 / (amounts.size * 12L),
            )
        }
    }
}

/** One calendar month: what was saved, what all its days are worth, and how many days are saved and pending. */
data class MonthSum(val first: LocalDate, val saved: Long, val possible: Long, val savedDays: Int, val pendingDays: Int)

/** Everything the screens show, worked out from the saved data. */
class Stats(val challenge: Challenge, val today: Int) {
    private val c = challenge
    val savedIndices: List<Int> = c.days.indices.filter { c.days[it].saved }

    /** Goes past [today] when the phone's date was set back, so that what is already saved still counts everywhere. */
    private val lastSeen = min(maxOf(today, savedIndices.lastOrNull() ?: -1, c.entries.maxOfOrNull { it.dayIndex } ?: -1), c.length - 1)
    val fromDays: Long = savedIndices.sumOf { c.amountAt(it) }
    private val entriesTotal: Long = c.entries.sumOf { it.amountMinor }
    val saved: Long = max(0L, fromDays + entriesTotal)
    val total: Long = c.days.indices.sumOf { c.amountAt(it) }
    val pending: List<Int> = (0 until min(max(today, 0), c.length)).filter { !c.days[it].saved }
    val pendingAmount: Long = pending.sumOf { c.amountAt(it) }

    /** Days that count so far: all earlier days, and today once it is saved. */
    val daysSoFar: Int = maxOf(0, min(today, c.length), (savedIndices.lastOrNull() ?: -1) + 1)
    val consistency: Int = if (daysSoFar == 0) 0 else savedIndices.size * 100 / daysSoFar
    val streak: Int = run {
        var i = if (lastSeen >= 0 && today < c.length && !c.days[lastSeen].saved) lastSeen - 1 else lastSeen
        var n = 0
        while (i >= 0 && c.days[i].saved) { n++; i-- }
        n
    }
    val bestStreak: Int = run {
        var best = 0
        var n = 0
        for (i in 0..lastSeen) { n = if (c.days[i].saved) n + 1 else 0; best = max(best, n) }
        best
    }
    val biggestIndex: Int? = savedIndices.maxByOrNull { c.amountAt(it) }

    /** For the shades of the days. The biggest card counts, so that one very large own amount does not make all others pale. */
    private val biggestCard: Long by lazy { c.days.indices.maxOf { c.cardAt(it) } }
    fun shareOf(index: Int): Float = min(1f, c.amountAt(index).toFloat() / biggestCard)

    val average: Long = if (savedIndices.isEmpty()) 0L else fromDays / savedIndices.size

    /**
     * What will be there at the end: everything saved so far, and from the days still to come as large a part
     * as was saved until now. Pending days are not counted, so this can only grow when they are filled.
     */
    val estimate: Long = run {
        val coming = (max(today, 0) until c.length).filter { !c.days[it].saved }.sumOf { c.amountAt(it) }
        if (daysSoFar == 0) saved else saved + coming * min(savedIndices.size, daysSoFar) / daysSoFar
    }
    val progress: Float = if (total == 0L) 0f else min(1f, saved.toFloat() / total)

    /** Running total for each day up to today. An early saving that was undone later can leave a withdrawal without cover for some days; that shows as 0. */
    val cumulative: List<Long> = run {
        var sum = 0L
        (0..lastSeen).map { i ->
            sum += (if (c.days[i].saved) c.amountAt(i) else 0L) + c.entriesOn(i)
            max(0L, sum)
        }
    }

    /** Savings by calendar month, oldest first. Key is year * 100 + month. */
    val months: List<Pair<Int, Long>> = run {
        val map = linkedMapOf<Int, Long>()
        for (i in 0..lastSeen) {
            val key = c.dateAt(i).let { it.year * 100 + it.monthValue }
            map[key] = (map[key] ?: 0L) + (if (c.days[i].saved) c.amountAt(i) else 0L) + c.entriesOn(i)
        }
        map.map { it.key to max(0L, it.value) }
    }

    /** Nothing is saved yet, but it still can be. */
    val nothingYet: Boolean = savedIndices.isEmpty() && saved == 0L && today < c.length

    /** Every calendar month of the challenge, the first one first. */
    val calendar: List<MonthSum> by lazy {
        c.days.indices.groupBy { c.dateAt(it).withDayOfMonth(1) }.map { (first, days) ->
            val done = days.filter { c.days[it].saved }
            MonthSum(first, done.sumOf { c.amountAt(it) }, days.sumOf { c.amountAt(it) }, done.size, days.count { it < today && !c.days[it].saved })
        }
    }

    /**
     * Days needed for the goal at the current pace. Null when there is no pace yet,
     * unless the average of the plan may stand in for it ([orPlan]).
     */
    fun daysToGoal(goal: Long, orPlan: Boolean = false): Int? {
        val own = if (daysSoFar == 0) 0.0 else fromDays.toDouble() / daysSoFar
        val pace = if (own == 0.0 && orPlan) total.toDouble() / c.length else own
        if (pace <= 0.0) return null
        return kotlin.math.ceil((goal - saved) / pace).coerceIn(0.0, 1_000_000.0).toInt()
    }

    /** The date of the goal, or null when the challenge ends before it. */
    fun goalDate(daysNeeded: Int): LocalDate? = (max(today, 0) + daysNeeded).takeIf { it < c.length }?.let { c.dateAt(it) }

    private val lighterHelps = today < c.length - 1 && c.nextPlan(today) > LIGHT_MAX

    /** Nothing was saved in the last 7 days. */
    val savesNothing: Boolean = lighterHelps && today >= 7 && (1..7).all { !c.days[today - it].saved }

    /** In each of the last 5 saved days less than half of the card. */
    val savesLess: Boolean = lighterHelps && savedIndices.size >= 5 && savedIndices.takeLast(5).all { c.amountAt(it) * 2 < c.cardAt(it) }

    /** A lighter plan could help. */
    val needsLighterPlan: Boolean = savesNothing || savesLess
}
