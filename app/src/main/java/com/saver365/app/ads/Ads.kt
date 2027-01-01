package com.saver365.app.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.saver365.app.data.PhoneNotes
import com.saver365.app.growth.BannerResult
import com.saver365.app.growth.Event
import com.saver365.app.growth.Growth
import com.saver365.app.growth.BannerPlace
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.concurrent.thread

/**
 * Ads for as long as the app is open. Nothing of Google's ads SDK is touched while `ads_enabled` is false.
 * The order is always: consent where it is needed, then the start of the SDK, then the first request.
 */
class Ads(private val context: Context, private val growth: Growth, private val notes: PhoneNotes) {
    private val config get() = growth.values.ads

    /** What can appear while the app is open. Decided once when it opens. */
    private var plan: AdPlan? = null

    /** Too many taps on ads today, see `click_cap`. Banners that were hidden once stay hidden until the next start. */
    var cap by mutableStateOf(Cap.NONE)
        private set

    /** If the banner has its place at the bottom of the pages. Decided once when the app opens, null until then, so no page ever jumps. */
    var hasSlot: Boolean? by mutableStateOf(null)
        private set

    /** Ads may be asked for. This can also become true later, when the consent question was answered. */
    var allowed by mutableStateOf(false)
        private set

    /** Google wants a way back to the consent question in Settings. */
    var needsChoices by mutableStateOf(false)
        private set

    private val started = CompletableDeferred<Unit>()

    /** The consent question waits for this, so that it never lies over the first picture. */
    private val pageShown = CompletableDeferred<Unit>()
    private val scope = MainScope()

    fun pageShown() { pageShown.complete(Unit) }

    /** The entry of a page, or null when it has no banner. */
    fun place(page: BannerPlace): BannerPlace? = page.takeIf { config.bannersEnabled && it.enabled }

    /** Call before the first page is shown. [savedDays] is null while there is no challenge. */
    fun open(activity: Activity, savedDays: Int?, from: OpenedFrom) {
        if (hasSlot != null) return
        val day = today()
        cap = capNow()
        val wanted = adPlan(config, savedDays, cap, from, notes.splashAds.on(day), DebugTools.skipDays)
        plan = wanted
        hasSlot = runCatching { wanted.any && askConsent(activity) && wanted.banner && isOnline() }.getOrDefault(false)
    }

    /** One more smaller amount for a video. */
    fun mayShowVideo(): Boolean = allowed && plan?.video == true && cap != Cap.HARD && notes.videos.on(today()) < config.smallerAmount.maxPerDay

    /** Whether this start may show an ad before the first page. The consent must be known from last time. */
    fun maySplashAd(): Boolean = allowed && plan?.splash == true

    private fun today() = LocalDate.now().toEpochDay()
    private fun capNow() = capOf(config.clickCap, notes.adClicks.on(today()), notes.lastAdClick, System.currentTimeMillis())

    /** Every kind of ad reports its taps here. */
    fun clicked() {
        notes.adClicks.add(today())
        notes.lastAdClick = System.currentTimeMillis()
        cap = maxOf(cap, capNow())
    }

    /** True when it is already known from last time that ads are allowed. Otherwise this start stays without a banner. */
    private fun askConsent(activity: Activity): Boolean {
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        val request = ConsentRequestParameters.Builder().setConsentDebugSettings(DebugTools.consentSettings(activity)).build()
        consent.requestConsentInfoUpdate(activity, request, {
            // Shows the question only where it is needed and not answered yet.
            scope.launch {
                pageShown.await()
                if (!activity.isFinishing && !activity.isDestroyed) UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { follow(consent) }
            }
        }, { follow(consent) })
        follow(consent)
        return allowed
    }

    private fun follow(consent: ConsentInformation) {
        needsChoices = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (consent.canRequestAds() && !allowed) {
            allowed = true
            start()
        }
    }

    private fun start() {
        MobileAds.setRequestConfiguration(
            MobileAds.getRequestConfiguration().toBuilder().setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G).build(),
        )
        thread(name = "ads start") { runCatching { MobileAds.initialize(context) { started.complete(Unit) } } }
    }

    /** The first request has to wait for this. */
    suspend fun awaitStart() = started.await()

    private var reported = false

    /** Only the first answer of a session is sent. */
    fun reportBanner(result: BannerResult) {
        if (!reported) growth.send(Event.bannerResult(result))
        reported = true
    }

    fun showChoices(activity: Activity) = UserMessagingPlatform.showPrivacyOptionsForm(activity) { follow(UserMessagingPlatform.getConsentInformation(activity)) }

    fun close() = scope.cancel()

    private fun isOnline(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        return manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
