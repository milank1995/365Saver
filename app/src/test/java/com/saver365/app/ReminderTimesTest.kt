package com.saver365.app

import com.saver365.app.reminder.ReminderRow
import com.saver365.app.reminder.SNOOZE_MS
import com.saver365.app.reminder.dailyAgain
import com.saver365.app.reminder.nextDaily
import com.saver365.app.reminder.reminderRow
import com.saver365.app.reminder.snoozeAgain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderTimesTest {
    private val india = ZoneId.of("Asia/Kolkata")
    private fun at(text: String, zone: ZoneId = india) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()
    private val evening = 20 * 60

    @Test fun theNextReminderIsTodayOrTomorrow() {
        assertEquals(at("2027-01-05T20:00"), nextDaily(evening, at("2027-01-05T19:59"), india))
        assertEquals(at("2027-01-06T20:00"), nextDaily(evening, at("2027-01-05T20:00"), india))
        assertEquals(at("2028-01-01T00:00"), nextDaily(0, at("2027-12-31T23:59"), india))
    }

    @Test fun clocksThatChangeForSummer() {
        val berlin = ZoneId.of("Europe/Berlin")
        assertEquals(at("2027-03-28T20:00", berlin), nextDaily(evening, at("2027-03-27T20:01", berlin), berlin))
        // 2:30 does not exist on that night.
        assertEquals(at("2027-03-28T03:30", berlin), nextDaily(150, at("2027-03-28T01:00", berlin), berlin))
    }

    @Test fun anAlarmThatIsGoneIsSetAgain() {
        val now = at("2027-01-05T10:00")
        assertEquals("new phone", at("2027-01-05T20:00"), dailyAgain(evening, null, now, india))
        assertEquals("still to come", at("2027-01-05T20:00"), dailyAgain(evening, at("2027-01-05T20:00"), now, india))
        assertEquals("missed yesterday", at("2027-01-05T20:00"), dailyAgain(evening, at("2027-01-04T20:00"), now, india))
    }

    @Test fun openingTheAppDoesNotMoveALateReminderToTomorrow() {
        val planned = at("2027-01-05T20:00")
        assertEquals(planned, dailyAgain(evening, planned, at("2027-01-05T20:01"), india))
        assertEquals(planned, dailyAgain(evening, planned, at("2027-01-05T21:00"), india))
        assertEquals(at("2027-01-06T20:00"), dailyAgain(evening, planned, at("2027-01-05T21:01"), india))
        // It has rung, so tomorrow is planned already.
        assertEquals(at("2027-01-06T20:00"), dailyAgain(evening, at("2027-01-06T20:00"), at("2027-01-05T20:01"), india))
        // Planned for the time of another zone, or for the time before a change.
        assertEquals(at("2027-01-06T20:00"), dailyAgain(evening, at("2027-01-05T20:05"), at("2027-01-05T20:06"), india))
    }

    @Test fun theRowIsOnlyOnWhenItCanRing() {
        assertEquals(ReminderRow.ON, reminderRow(reminderOn = true, allowed = true))
        assertEquals(ReminderRow.NOT_ALLOWED, reminderRow(reminderOn = true, allowed = false))
        assertEquals(listOf(ReminderRow.OFF, ReminderRow.OFF), listOf(true, false).map { reminderRow(reminderOn = false, allowed = it) })
    }

    @Test fun aSnoozedReminderStays() {
        val until = at("2027-01-05T21:00")
        assertEquals(until, snoozeAgain(until, at("2027-01-05T20:30"), india))
        assertEquals("the phone was off", until, snoozeAgain(until, at("2027-01-05T22:00"), india))
        assertNull("the next day", snoozeAgain(until, at("2027-01-06T08:00"), india))
        assertNull(snoozeAgain(null, until, india))
        val back = at("2027-01-05T10:00")
        assertEquals("clock set back", back + SNOOZE_MS, snoozeAgain(until, back, india))
        val night = at("2027-01-06T00:30")
        assertEquals("over midnight", night, snoozeAgain(night, at("2027-01-05T23:40"), india))
    }
}
