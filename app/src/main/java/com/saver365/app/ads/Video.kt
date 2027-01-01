package com.saver365.app.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/** Google throws a loaded video away after an hour. */
private const val GOOD_FOR_MS = 55 * 60_000L

/** The rewarded video. It is loaded ahead, so the button for it only shows when there is one. */
class Video(private val context: Context, private val ads: Ads) {
    var ready by mutableStateOf(false)
        private set

    private var ad: RewardedAd? = null
    private var loadedAt = 0L
    private var loading = false

    /** Call it while the button may be shown. */
    suspend fun prepare(unitId: String) {
        if (ad != null && SystemClock.elapsedRealtime() - loadedAt < GOOD_FOR_MS) return
        ad = null
        ready = false
        if (loading || DebugTools.forced != null) return
        loading = true
        try { ads.awaitStart() } finally { loading = false }
        loading = true
        RewardedAd.load(context, unitFor(AdKind.REWARDED, unitId), AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(loaded: RewardedAd) {
                ad = loaded
                loadedAt = SystemClock.elapsedRealtime()
                loading = false
                ready = true
            }

            override fun onAdFailedToLoad(error: LoadAdError) { loading = false }
        })
    }

    /** [onEarned] comes only when the video was watched to its end, [onClosed] always, with false when it could not be shown. */
    fun show(activity: Activity, onEarned: () -> Unit, onClosed: (Boolean) -> Unit) {
        val video = ad
        ad = null
        ready = false
        if (video == null) return onClosed(false)
        video.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = onClosed(true)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = onClosed(false)
            override fun onAdClicked() = ads.clicked()
        }
        video.show(activity) { onEarned() }
    }
}
