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
import com.saver365.app.growth.BannerResult
import com.saver365.app.growth.Event
import com.saver365.app.growth.Growth
import com.saver365.app.growth.Remote
import kotlinx.coroutines.CompletableDeferred
import kotlin.concurrent.thread

/**
 * Ads for as long as the app is open. Nothing of Google's ads SDK is touched while `ads_enabled` is false.
 * The order is always: consent where it is needed, then the start of the SDK, then the first request.
 */
class Ads(private val context: Context, private val growth: Growth) {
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

    fun isOn(key: Remote): Boolean = DebugTools.isOn(key) ?: growth.isOn(key)

    /** Call before the first page is shown. [savedDays] is null while there is no challenge. */
    fun open(activity: Activity, savedDays: Int?) {
        if (hasSlot != null) return
        hasSlot = runCatching { wanted(savedDays) && askConsent(activity) && isOnline() }.getOrDefault(false)
    }

    private fun wanted(savedDays: Int?) =
        savedDays != null && isOn(Remote.ADS_ENABLED) && (DebugTools.skipDays || savedDays >= growth.number(Remote.ADS_MIN_SAVED_DAYS))

    /** True when it is already known from last time that ads are allowed. Otherwise this start stays without a banner. */
    private fun askConsent(activity: Activity): Boolean {
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        val request = ConsentRequestParameters.Builder().setConsentDebugSettings(DebugTools.consentSettings(activity)).build()
        consent.requestConsentInfoUpdate(activity, request, {
            // Shows the question only where it is needed and not answered yet.
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { follow(consent) }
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

    private fun isOnline(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        return manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
