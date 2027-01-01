package com.saver365.app.reminder

import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

const val SNOOZE_MS = 3_600_000L

/** Android may ring up to an hour late. Until then a reminder that did not ring yet is not moved to the next day. */
private const val LATE_MS = 3_600_000L

private fun local(at: Long, zone: ZoneId): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(at), zone)

/** The next time of the daily reminder after [now], in milliseconds. */
fun nextDaily(minuteOfDay: Int, now: Long, zone: ZoneId): Long {
    val today = local(now, zone)
    val next = today.toLocalDate().atTime(LocalTime.of(minuteOfDay / 60, minuteOfDay % 60))
    return (if (next.isAfter(today)) next else next.plusDays(1)).atZone(zone).toInstant().toEpochMilli()
}

/**
 * When to ring if the alarm may be gone. [planned] is the time that was set last, and stays in the past until the reminder has rung.
 * Just missed, it rings now: otherwise opening the app a minute after the time would move the reminder to tomorrow.
 */
fun dailyAgain(minuteOfDay: Int, planned: Long?, now: Long, zone: ZoneId): Long {
    val waits = planned != null && planned <= now && now - planned <= LATE_MS && local(planned, zone).let { it.hour * 60 + it.minute } == minuteOfDay
    return if (waits) planned!! else nextDaily(minuteOfDay, now, zone)
}

/** What the reminder row does. A reminder that cannot be shown is never called on; its setting and time stay for when it is allowed again. */
enum class ReminderRow { ON, OFF, NOT_ALLOWED }

fun reminderRow(reminderOn: Boolean, allowed: Boolean): ReminderRow = when {
    !reminderOn -> ReminderRow.OFF // Its panel asks for the permission.
    allowed -> ReminderRow.ON
    else -> ReminderRow.NOT_ALLOWED
}

/** When a snoozed reminder has to ring if its alarm may be gone: also when its time has passed today. Null when there is none or it was for another day. */
fun snoozeAgain(until: Long?, now: Long, zone: ZoneId): Long? = when {
    until == null -> null
    // The clock was set back.
    until > now -> minOf(until, now + SNOOZE_MS)
    local(until, zone).toLocalDate() == local(now, zone).toLocalDate() -> until
    else -> null
}
