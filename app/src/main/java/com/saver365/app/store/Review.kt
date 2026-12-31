package com.saver365.app.store

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory
import com.saver365.app.ads.DebugTools
import com.saver365.app.data.PhoneNotes
import com.saver365.app.growth.Growth
import com.saver365.app.growth.Remote
import java.time.LocalDate

private const val DAYS_BETWEEN = 60

/** At most once in 60 days. A last time that lies in the future comes from a wrong clock and does not count. */
fun mayAskForReview(today: Long, last: Long): Boolean = last < 0 || today - last !in 0 until DAYS_BETWEEN

/** Google's own rating question. Google decides if it really appears and never tells. When anything fails, nobody notices. */
class Review(private val growth: Growth, private val notes: PhoneNotes) {
    fun ask(activity: Activity) {
        val today = LocalDate.now().toEpochDay()
        if (!growth.isOn(Remote.REVIEW_ENABLED) || !mayAskForReview(today, notes.reviewDay)) return
        val manager = DebugTools.reviews(activity) ?: ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnSuccessListener { info ->
            if (activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener
            notes.reviewDay = today
            manager.launchReviewFlow(activity, info)
        }
    }
}
