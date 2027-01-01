package com.saver365.app.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import com.saver365.app.growth.AppOpenPlace
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** The one full screen ad between the first picture and the first page. */
class AppOpen(private val context: Context, private val ads: Ads) {
    /** Loads the ad. Null when there is none or it was not there by [until], on the clock of [SystemClock.elapsedRealtime]. */
    suspend fun load(place: AppOpenPlace, until: Long): AppOpenAd? = withTimeoutOrNull((until - SystemClock.elapsedRealtime()).coerceAtLeast(0)) {
        ads.awaitStart()
        DebugTools.forced?.let {
            if (it == Forced.NO_ANSWER) awaitCancellation()
            delay(500)
            return@withTimeoutOrNull null
        }
        val answer = CompletableDeferred<AppOpenAd?>()
        AppOpenAd.load(context, unitFor(AdKind.APP_OPEN, place.unitId), AdRequest.Builder().build(), object : AppOpenAd.AppOpenAdLoadCallback() {
            override fun onAdLoaded(ad: AppOpenAd) { answer.complete(ad) }
            override fun onAdFailedToLoad(error: LoadAdError) { answer.complete(null) }
        })
        answer.await()
    }

    /** Returns when the ad covers the screen, or at once when it cannot be shown. The page is then drawn below it. */
    suspend fun show(activity: Activity, ad: AppOpenAd): Boolean {
        // The user may have left the app in the meantime.
        if ((activity as ComponentActivity).lifecycle.currentState != Lifecycle.State.RESUMED) return false
        val answer = CompletableDeferred<Boolean>()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() { answer.complete(true) }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { answer.complete(false) }
            override fun onAdClicked() = ads.clicked()
        }
        ad.show(activity)
        return answer.await()
    }
}
