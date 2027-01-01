package com.saver365.app.ads

import android.app.Activity
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.saver365.app.growth.BannerResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the slot shows. */
enum class BannerState { LOADING, SHOWN, TIP }

/** After this time without an answer the shimmer ends. */
const val SHIMMER_AT_MOST_MS = 10_000L
const val FIRST_RETRY_MS = 60_000L
private const val LONGEST_RETRY_MS = 960_000L

/** One minute, then twice as long each time, up to 16 minutes. */
fun nextWait(before: Long): Long = (before * 2).coerceAtMost(LONGEST_RETRY_MS)

fun answerOf(code: Int): BannerResult = if (code == AdRequest.ERROR_CODE_NO_FILL || code == AdRequest.ERROR_CODE_MEDIATION_NO_FILL) BannerResult.EMPTY else BannerResult.ERROR

/** All pages with the same [unitId] share one banner. Changing the page does not touch it. */
class Banner(private val activity: Activity, private val ads: Ads, private val unitId: String, widthDp: Int) {
    /** The first page that shows it was opened. Before that nothing is asked for. */
    var wanted by mutableStateOf(false)

    // The large kind is newer, but takes up to a fifth of the screen. The spec asks for the standard one.
    @Suppress("DEPRECATION")
    private val size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp)

    /** Known before anything is loaded, so the place for it never changes. */
    val heightPx: Int = size.getHeightInPixels(activity)

    var state by mutableStateOf(BannerState.LOADING)
        private set
    var view: AdView? by mutableStateOf(null)
        private set

    private var answer = CompletableDeferred<BannerResult>()

    /** Asks until there is an ad; after that AdMob itself changes the ad. [inFront] waits until the app can be seen. */
    suspend fun run(inFront: suspend () -> Unit) = coroutineScope {
        launch {
            delay(SHIMMER_AT_MOST_MS)
            if (state == BannerState.LOADING) state = BannerState.TIP
        }
        ads.awaitStart()
        var wait = FIRST_RETRY_MS
        while (true) {
            inFront()
            val result = ask()
            ads.reportBanner(result)
            if (result == BannerResult.SHOWN) {
                state = BannerState.SHOWN
                break
            }
            state = BannerState.TIP
            delay(wait)
            wait = nextWait(wait)
        }
    }

    private suspend fun ask(): BannerResult {
        DebugTools.forced?.let {
            if (it == Forced.NO_ANSWER) awaitCancellation()
            delay(1500)
            return if (it == Forced.NO_AD) BannerResult.EMPTY else BannerResult.ERROR
        }
        answer = CompletableDeferred()
        val banner = view ?: AdView(activity).also {
            it.setAdSize(size)
            it.adUnitId = unitFor(AdKind.BANNER, unitId)
            it.adListener = object : AdListener() {
                override fun onAdLoaded() { answer.complete(BannerResult.SHOWN) }
                override fun onAdFailedToLoad(error: LoadAdError) { answer.complete(answerOf(error.code)) }
                override fun onAdClicked() = ads.clicked()
            }
            view = it
        }
        banner.loadAd(AdRequest.Builder().build())
        return answer.await()
    }

    /** Behind a celebration or the keyboard there must be nothing to tap. */
    fun hide(hidden: Boolean) { view?.visibility = if (hidden) View.INVISIBLE else View.VISIBLE }

    fun resume() { view?.resume() }
    fun pause() { view?.pause() }
    /** Too many taps: the saving tip takes the place of the ad. */
    fun stop() {
        close()
        state = BannerState.TIP
    }

    fun close() { view?.destroy(); view = null }
}
