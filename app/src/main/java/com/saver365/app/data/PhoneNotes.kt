package com.saver365.app.data

import android.content.Context
import androidx.core.content.edit

/** Small things about this phone, not about the savings. They are not in the backup file and stay after "Delete all data". */
class PhoneNotes(context: Context) {
    private val store = context.getSharedPreferences("phone", Context.MODE_PRIVATE)

    /** The day of the last smaller amount for a video; there is one a day. */
    var videoDay: Long
        get() = store.getLong("video_day", -1)
        set(value) = store.edit { putLong("video_day", value) }

    /** The day of the last rating question. */
    var reviewDay: Long
        get() = store.getLong("review_day", -1)
        set(value) = store.edit { putLong("review_day", value) }

    /** The newest version whose optional update was offered. */
    var offeredVersion: Int
        get() = store.getInt("offered_version", 0)
        set(value) = store.edit { putInt("offered_version", value) }
}
