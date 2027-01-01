package com.saver365.app.ads

import android.app.Activity
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.saver365.app.growth.BannerResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** EMPTY: there was no ad. The next request goes out in the background, and only an ad brings the space back. */
enum class BannerState { LOADING, SHOWN, EMPTY }

private val RetrySeconds = listOf(30, 60, 120, 240, 600)

/** The time until the next request, after [failures] requests without an ad. */
fun waitAfter(failures: Int): Long = RetrySeconds[(failures - 1).coerceIn(RetrySeconds.indices)] * 1000L

/**
 * If a page has the space for the banner now. [open] is how it was, [wanted] how it should be. A [busy] page only gives the space up:
 * if it came back there, the page would move under the finger and a tap could land on the ad.
 */
fun bannerOpen(open: Boolean, wanted: Boolean, busy: Boolean): Boolean = wanted && (open || !busy)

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

    /** An ad is there and stays, also without internet, or the first one is on its way. */
    fun needsSpace(hideWhenEmpty: Boolean): Boolean = state == BannerState.SHOWN || !hideWhenEmpty || isLoading

    val isLoading: Boolean get() = state == BannerState.LOADING && ads.online

    /** Asks until there is an ad; after that AdMob itself changes the ad. Starts again when the internet comes back. [inFront] waits until the app can be seen. */
    suspend fun run(inFront: suspend () -> Unit) {
        ads.awaitStart()
        snapshotFlow { ads.online }.collectLatest { online ->
            if (!online || state == BannerState.SHOWN) return@collectLatest
            state = BannerState.LOADING
            var failures = 0
            while (state != BannerState.SHOWN) {
                inFront()
                val result = ask()
                ads.reportBanner(result)
                if (result == BannerResult.SHOWN) break
                state = BannerState.EMPTY
                delay(waitAfter(++failures))
            }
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
                override fun onAdLoaded() {
                    state = BannerState.SHOWN
                    answer.complete(BannerResult.SHOWN)
                }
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
    /** Too many taps: no more ads for now. */
    fun stop() {
        close()
        state = BannerState.EMPTY
    }

    fun close() { view?.destroy(); view = null }
}
