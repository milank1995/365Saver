package com.saver365.app.ads

import android.app.Activity
import android.content.Context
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
import com.saver365.app.online.Internet
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.time.LocalDate
import kotlin.concurrent.thread

/**
 * Ads for as long as the app is open. Nothing of Google's ads SDK is touched while `ads_enabled` is false.
 * The order is always: consent where it is needed, then the start of the SDK, then the first request.
 */
class Ads(private val context: Context, private val growth: Growth, private val notes: PhoneNotes, private val internet: Internet) {
    private val config get() = growth.values.ads

    /** What can appear while the app is open. Decided once when it opens. */
    private var plan: AdPlan? by mutableStateOf(null)

    /** The app was opened without a challenge, so nothing was planned yet. */
    private var inSetup = false
    private var activity: WeakReference<Activity>? = null

    fun attach(activity: Activity) { this.activity = WeakReference(activity) }

    /** Too many taps on ads today, see `click_cap`. Banners that were hidden once stay hidden until the next start. */
    var cap by mutableStateOf(Cap.NONE)
        private set

    /** Internet that Android has checked, not only a Wi-Fi that is switched on. */
    var online by mutableStateOf(true)
        private set

    /** An ad of any kind can appear while the app is open. */
    val planned: Boolean get() = plan?.any == true

    /** As it was last time, until the consent is known again. */
    private var expected by mutableStateOf(false)

    /** Banners get their place. This becomes true while the app is open when the consent was not known before. */
    val hasBanners: Boolean get() = (allowed || expected) && plan?.banner == true

    /** Ads may be asked for. This can also become true later, when the consent question was answered. */
    var allowed by mutableStateOf(false)
        private set

    /** Google wants a way back to the consent question in Settings. */
    var needsChoices by mutableStateOf(false)
        private set

    private val started = CompletableDeferred<Unit>()

    /** Nothing but the ad at the start asks before the first page is shown. The consent question never lies over the first picture. */
    private val pageShown = CompletableDeferred<Unit>()
    private var asked = false
    private val scope = MainScope()

    fun pageShown(activity: Activity) {
        pageShown.complete(Unit)
        if (planned) ask(activity)
    }

    private fun ask(activity: Activity) {
        if (asked) return
        asked = true
        runCatching { askConsent(activity) }
    }

    /** The entry of a page, or null when it has no banner. */
    fun place(page: BannerPlace): BannerPlace? = page.takeIf { config.bannersEnabled && it.enabled }

    /** Call before the first page is shown. [savedDays] is null while there is no challenge. */
    fun open(activity: Activity, savedDays: Int?, from: OpenedFrom) {
        if (plan != null) return
        val day = today()
        cap = capNow()
        val wanted = adPlan(config, savedDays, cap, from, notes.splashAds.on(day), DebugTools.skipDays)
        plan = wanted
        inSetup = savedDays == null
        online = internet.isThere()
        expected = notes.adsAllowed
        if (wanted.splash && online || wanted.any && pageShown.isCompleted) ask(activity)
    }

    /** The first challenge was started. Call before its first page is shown. Without this there would be no ads until the next start. */
    fun openAfterSetup() {
        val here = activity?.get()?.takeIf { !it.isFinishing && !it.isDestroyed } ?: return
        if (!inSetup) return
        plan = null
        open(here, savedDays = 0, OpenedFrom.BACK)
    }

    /** One more smaller amount for a video. */
    fun mayShowVideo(): Boolean = allowed && plan?.video == true && cap != Cap.HARD && notes.videos.on(today()) < config.smallerAmount.maxPerDay

    /** Whether this start may show an ad before the first page. The consent must be known from last time. Without internet nobody waits. */
    fun maySplashAd(): Boolean = allowed && online && plan?.splash == true

    private fun today() = LocalDate.now().toEpochDay()
    private fun capNow() = capOf(config.clickCap, notes.adClicks.on(today()), notes.lastAdClick, System.currentTimeMillis())

    /** Every kind of ad reports its taps here. */
    fun clicked() {
        notes.adClicks.add(today())
        notes.lastAdClick = System.currentTimeMillis()
        cap = maxOf(cap, capNow())
    }

    /** Follows the connection for as long as somebody waits for it. */
    suspend fun followInternet() = internet.there.collect { online = it }

    private var asking = false
    private var unanswered = false

    /** The app was opened without internet, so the consent is still not known. A question may come up, so call it only when that disturbs nobody. */
    fun askAgain(activity: Activity) {
        if (unanswered && !asking && !allowed) runCatching { askConsent(activity) }
    }

    private fun askConsent(activity: Activity) {
        asking = true
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        val request = ConsentRequestParameters.Builder().setConsentDebugSettings(DebugTools.consentSettings(activity)).build()
        consent.requestConsentInfoUpdate(activity, request, {
            // Shows the question only where it is needed and not answered yet.
            scope.launch {
                pageShown.await()
                if (activity.isFinishing || activity.isDestroyed) answered(consent, false)
                else UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error -> answered(consent, error == null) }
            }
        }, { answered(consent, false) })
        // Known from last time.
        follow(consent)
    }

    private fun answered(consent: ConsentInformation, known: Boolean) {
        asking = false
        unanswered = !known
        follow(consent)
        expected = false
        notes.adsAllowed = allowed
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
}
