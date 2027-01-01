package com.saver365.app.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.saver365.app.MainActivity
import com.saver365.app.R
import com.saver365.app.SaverApp
import com.saver365.app.data.PhoneNotes
import com.saver365.app.growth.Event
import com.saver365.app.growth.Page
import com.saver365.app.growth.Tap
import com.saver365.app.inAppLanguage
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Money
import com.saver365.app.logic.Stats
import com.saver365.app.widget.TodayWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

object Reminder {
    private const val CHANNEL = "daily_reminder"
    private const val OLD_CHANNEL = "daily"
    private const val ID = 365

    const val ACTION_DAILY = "com.saver365.app.DAILY"
    const val ACTION_SNOOZED = "com.saver365.app.SNOOZED"
    const val ACTION_LATER = "com.saver365.app.LATER"
    const val ACTION_SAVED = "com.saver365.app.SAVED"
    const val EXTRA_DATE = "date"
    const val EXTRA_OPENED = "from_reminder"

    /**
     * Sets the next reminder. It may ring a few minutes late when the phone sleeps;
     * exact alarms would need a special permission that this app does not need.
     */
    fun schedule(context: Context, minuteOfDay: Int) {
        daily(context, nextDaily(minuteOfDay, System.currentTimeMillis(), ZoneId.systemDefault()))
    }

    private fun daily(context: Context, at: Long) {
        PhoneNotes(context).reminderAt = at
        alarm(context, at, ACTION_DAILY)
    }

    fun snooze(context: Context) {
        val at = System.currentTimeMillis() + SNOOZE_MS
        PhoneNotes(context).snoozedUntil = at
        alarm(context, at, ACTION_SNOOZED)
    }

    /**
     * Sets both alarms again, because Android forgets them without telling: when the phone stops the app, restarts or changes its clock,
     * and on a new phone with the old backup. An alarm that is still there is only replaced by the same one.
     */
    fun restore(context: Context, minuteOfDay: Int) {
        val notes = PhoneNotes(context)
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        daily(context, dailyAgain(minuteOfDay, notes.reminderAt, now, zone))
        val snoozed = snoozeAgain(notes.snoozedUntil, now, zone)
        notes.snoozedUntil = snoozed
        if (snoozed != null) alarm(context, snoozed, ACTION_SNOOZED)
    }

    fun cancel(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        alarms.cancel(broadcast(context, ACTION_DAILY))
        alarms.cancel(broadcast(context, ACTION_SNOOZED))
        PhoneNotes(context).run { reminderAt = null; snoozedUntil = null }
        hide(context)
    }

    fun hide(context: Context) = NotificationManagerCompat.from(context).cancel(ID)

    private fun alarm(context: Context, at: Long, action: String) {
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, broadcast(context, action))
    }

    private fun broadcast(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(EXTRA_DATE, LocalDate.now().toEpochDay()),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Permission is given and notifications are not switched off in the phone, neither for this app nor for the reminder alone. */
    fun canNotify(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        // The channel does not exist before the first notification.
        return hasPermission(context) && manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Today's amount, the streak and two quick buttons. */
    fun showToday(context: Context, challenge: Challenge, money: Money) {
        val texts = context.inAppLanguage()
        val stats = Stats(challenge, challenge.indexOf(LocalDate.now()))
        val day = challenge.days.getOrNull(stats.today) ?: return
        val amount = money.text(challenge.amountAt(stats.today))
        val title = when {
            day.saved -> texts.getString(R.string.amount_saved, amount)
            day.opened -> texts.getString(R.string.notify_save, amount)
            else -> texts.getString(R.string.reminder_text)
        }
        val line = when {
            stats.streak > 1 && !day.saved -> texts.getString(R.string.notify_streak, stats.streak.toString())
            stats.pending.isNotEmpty() -> texts.resources.getQuantityString(R.plurals.days_pending, stats.pending.size, stats.pending.size.toString()) + ", " + money.text(stats.pendingAmount)
            else -> texts.getString(R.string.notify_plain)
        }
        val total = texts.getString(R.string.total_saved) + ": " + money.text(stats.saved) + " / " + money.text(stats.total)
        val builder = base(context, texts, title, line)
            .setStyle(NotificationCompat.BigTextStyle().bigText(line + "\n" + total))
        if (!day.saved) {
            if (day.opened) {
                builder.addAction(R.drawable.ic_check, texts.getString(R.string.confirm_saved, amount), broadcast(context, ACTION_SAVED))
            } else {
                builder.addAction(R.drawable.ic_tap, texts.getString(R.string.notify_open), openApp(context))
            }
            builder.addAction(R.drawable.ic_schedule, texts.getString(R.string.notify_later), broadcast(context, ACTION_LATER))
        }
        post(context, builder.build())
    }

    /** Short confirmation after "Saved" was tapped in the notification. */
    fun showSaved(context: Context, amount: String, total: String) {
        val texts = context.inAppLanguage()
        val title = texts.getString(R.string.amount_saved, amount)
        val line = texts.getString(R.string.total_saved) + ": " + total
        post(context, base(context, texts, title, line).setSilent(true).setTimeoutAfter(6_000).build())
    }

    private fun base(context: Context, texts: Context, title: String, line: String): NotificationCompat.Builder {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_CHANNEL)
        manager.createNotificationChannel(
            // High, so that it slides in at the top like a message.
            NotificationChannel(CHANNEL, texts.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_HIGH),
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setContentTitle(title)
            .setContentText(line)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra(EXTRA_OPENED, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun post(context: Context, notification: Notification) {
        if (!canNotify(context)) return
        try {
            NotificationManagerCompat.from(context).notify(ID, notification)
        } catch (_: SecurityException) {
            // Permission was taken away in the meantime.
        }
    }
}

/** Work without a page. Firebase starts after it, as no page does that. */
fun BroadcastReceiver.inBackground(context: Context, work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            work()
            val app = context.applicationContext as SaverApp
            if (!app.wasOpen) app.growth.begin()
        } finally { pending.finish() }
    }
}

/** The daily alarm and the two buttons inside the notification. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = inBackground(context) {
        val app = context.applicationContext as SaverApp
        val repository = app.repository
        val settings = repository.settings.first()
        val money = Money(repository.country(settings))
        when (intent.action) {
            Reminder.ACTION_LATER -> {
                app.growth.send(Event.buttonTap(Tap.REMINDER_LATER, Page.NOTIFICATION))
                Reminder.hide(context)
                Reminder.snooze(context)
            }

            Reminder.ACTION_SAVED -> {
                app.growth.send(Event.buttonTap(Tap.SAVE, Page.NOTIFICATION))
                // The day that the notification was about, even if it is tapped after midnight.
                val date = LocalDate.ofEpochDay(intent.getLongExtra(Reminder.EXTRA_DATE, LocalDate.now().toEpochDay()))
                Reminder.hide(context)
                val amount = repository.saveDate(date, settings.place)
                val challenge = repository.challenge.first()
                TodayWidget.refresh(context)
                if (amount != null && challenge != null) {
                    app.reportSaved(challenge, challenge.indexOf(date))
                    Reminder.showSaved(context, money.text(amount), money.text(Stats(challenge, challenge.indexOf(date)).saved))
                }
            }

            else -> {
                val snoozed = intent.action == Reminder.ACTION_SNOOZED
                if (snoozed) PhoneNotes(context).snoozedUntil = null
                if (!settings.reminderOn) return@inBackground
                if (snoozed) Reminder.restore(context, settings.reminderMinute) else Reminder.schedule(context, settings.reminderMinute)
                val challenge = repository.challenge.first() ?: return@inBackground
                val today = challenge.indexOf(LocalDate.now())
                // Quiet when today is already saved or the challenge is not running.
                if (today in 0 until challenge.length && !challenge.days[today].saved) Reminder.showToday(context, challenge, money)
            }
        }
    }
}

/** Alarms are lost when the phone restarts, the app updates or the clock changes. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = inBackground(context) {
        val settings = (context.applicationContext as SaverApp).repository.settings.first()
        if (settings.reminderOn) Reminder.restore(context, settings.reminderMinute)
        TodayWidget.refresh(context) // Another date may mean another day.
    }
}
