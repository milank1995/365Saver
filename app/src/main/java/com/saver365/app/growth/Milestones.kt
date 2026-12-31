package com.saver365.app.growth

import com.saver365.app.logic.Stats

/** Marks in Settings.counted, so that what happens "for the first time" is sent only once. */
private const val FIRST_DAY = "first_day"
private const val COMPLETE = "complete"
private val Streaks = listOf(Triple(7, "streak_7", Event.streak7), Triple(30, "streak_30", Event.streak30), Triple(100, "streak_100", Event.streak100))
private const val LONG_STREAK = 3

/** What became true with a day that was just saved: the mark to keep and the event to send. */
fun newMilestones(after: Stats, savedIndex: Int, counted: Set<String>): List<Pair<String, Event>> = buildList {
    if (after.savedIndices.size == 1) add(FIRST_DAY to Event.firstDaySaved)
    Streaks.forEach { (days, mark, event) -> if (after.streak >= days) add(mark to event) }
    if (savedIndex == after.challenge.length - 1) add(COMPLETE to Event.challengeComplete)
}.filter { (mark, _) -> mark !in counted }

/** The next challenge can be completed again. */
fun marksForNewChallenge(counted: Set<String>): Set<String> = counted - COMPLETE

/** The first missed day after the last streak of three or more days, or null. Only days that are over can be missed. */
fun lostStreakAt(stats: Stats): Int? {
    val days = stats.challenge.days
    var i = minOf(stats.today, days.size) - 1
    while (i >= 0 && days[i].saved) i--
    while (i >= 0 && !days[i].saved) i--
    if (i < 0) return null
    val missed = i + 1
    while (i >= 0 && days[i].saved) i--
    return missed.takeIf { it - 1 - i >= LONG_STREAK }
}
