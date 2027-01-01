package com.saver365.app.data

import android.content.Context
import androidx.core.content.edit

/** Small things about this phone, not about the savings. They are not in the backup file and stay after "Delete all data". */
class PhoneNotes(context: Context) {
    private val store = context.getSharedPreferences("phone", Context.MODE_PRIVATE)

    /** Counts something for one day only. The next day, or after a change of the date, it starts from 0 again. */
    inner class PerDay(private val dayKey: String, private val countKey: String) {
        fun on(day: Long): Int = if (store.getLong(dayKey, -1) == day) store.getInt(countKey, 1) else 0
        fun add(day: Long) {
            val count = on(day) + 1
            store.edit { putLong(dayKey, day); putInt(countKey, count) }
        }
    }

    /** Ads at the start of the app. */
    val splashAds = PerDay("splash_ad_day", "splash_ad_count")
    val adClicks = PerDay("ad_click_day", "ad_click_count")

    /** Ads could be asked for the last time, so the first page keeps the place for a banner before Google's SDK is asked. */
    var adsAllowed: Boolean
        get() = store.getBoolean("ads_allowed", false)
        set(value) = store.edit { putBoolean("ads_allowed", value) }

    /** When an ad was tapped last, in milliseconds. */
    var lastAdClick: Long
        get() = store.getLong("ad_click_at", 0)
        set(value) = store.edit { putLong("ad_click_at", value) }

    /** The announcement that was shown last. */
    var announced: String
        get() = store.getString("announced", null).orEmpty()
        set(value) = store.edit { putString("announced", value) }

    /** When there was internet for the last time, in milliseconds. 0 when that is not known. */
    var lastOnline: Long
        get() = store.getLong("last_online", 0)
        set(value) = store.edit { putLong("last_online", value) }

    /** When the daily reminder rings next, in milliseconds. In the past while it has not rung yet. Null when nothing was planned on this phone. */
    var reminderAt: Long?
        get() = time("reminder_at")
        set(value) = time("reminder_at", value)

    /** When the reminder that was put off for an hour rings. Null when there is none. */
    var snoozedUntil: Long?
        get() = time("snoozed_until")
        set(value) = time("snoozed_until", value)

    private fun time(key: String): Long? = store.getLong(key, 0).takeIf { it > 0 }
    private fun time(key: String, value: Long?) = store.edit { if (value != null) putLong(key, value) else remove(key) }

    /** The theme of the app. The first picture needs it before the settings are read. */
    var theme: ThemeMode
        get() = ThemeMode.entries.find { it.name == store.getString("theme", null) } ?: ThemeMode.SYSTEM
        set(value) = store.edit { putString("theme", value.name) }

    /** Pages whose "?" has shown itself. It does that once for each page. */
    fun helpSeen(page: String): Boolean = store.getBoolean("help_$page", false)
    fun helpShown(page: String) = store.edit { putBoolean("help_$page", true) }

    /** The day of the last rating question. */
    var reviewDay: Long
        get() = store.getLong("review_day", -1)
        set(value) = store.edit { putLong("review_day", value) }

    /** The newest version whose optional update was offered. */
    var offeredVersion: Int
        get() = store.getInt("offered_version", 0)
        set(value) = store.edit { putInt("offered_version", value) }
}
