package com.saver365.app.growth

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.core.content.edit
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.saver365.app.BuildConfig
import com.saver365.app.ads.DebugTools
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The manifest switches all collection off, so nothing leaves the phone before [allow] was called with true. Debug builds never send.
 * Firebase itself only starts with [begin], after the first page is shown. Until then events wait, and the four settings come from a copy on the phone.
 */
class FirebaseGrowth(private val context: Context) : Growth {
    /** Only there once Firebase runs. */
    private class Services(context: Context) {
        init { FirebaseApp.initializeApp(context) }
        val analytics = FirebaseAnalytics.getInstance(context)
        val crashes = FirebaseCrashlytics.getInstance()
        val config = FirebaseRemoteConfig.getInstance()
    }

    private var services: Services? = null
    private var begun = false
    private var failed = false

    /** What Remote Config sent last, for a start that does not wait for Firebase. Only there while usage data may be sent. */
    private val copy = context.getSharedPreferences("remote", Context.MODE_PRIVATE)

    private var allowed: Boolean? = null

    /** What happened while the settings were still being read or Firebase was not started. */
    private val waiting = mutableListOf<Services.() -> Unit>()

    private val known = CompletableDeferred<Unit>()
    /** Until something was sent, and always while nothing may be sent, the defaults of the app count. */
    @Volatile override var values = RemoteValues.read(DebugTools::json)
        private set
    override val strict = MutableStateFlow(values.strict)

    @Synchronized
    override fun allow(on: Boolean) {
        val now = on && BuildConfig.SENDS_USAGE
        val before = allowed
        if (now == before) return
        allowed = now
        if (now) {
            // What was fetched now counts from the next start, so nothing changes while the app is open.
            if (!known.isCompleted) use(RemoteValues.read { DebugTools.json(it) ?: copy.getString(it.key, null) })
        } else {
            // What was kept for later must not go out when the switch comes back on.
            waiting.clear()
            copy.edit { clear() }
            use(RemoteValues.read(DebugTools::json))
        }
        known.complete(Unit)
        services?.let { tell(it, now, before == true) }
    }

    override fun begin(): Boolean {
        synchronized(this) {
            if (begun) return false
            begun = true
        }
        // This takes a while, and the page must be able to send events meanwhile.
        val started = runCatching { Services(context) }.getOrNull()
        synchronized(this) {
            services = started
            failed = started == null
            if (started == null) waiting.clear() else allowed?.let { tell(started, it, wasOn = false) }
        }
        return started != null
    }

    private fun tell(to: Services, now: Boolean, wasOn: Boolean) {
        to.analytics.setAnalyticsCollectionEnabled(now)
        to.crashes.setCrashlyticsCollectionEnabled(now)
        if (now) {
            waiting.forEach { to.it() }
            waiting.clear()
            runCatching { to.config.fetchAndActivate().addOnSuccessListener { arrived(to.config) } }
        } else {
            to.crashes.deleteUnsentReports()
            if (wasOn) to.analytics.resetAnalyticsData()
        }
    }

    /** Firebase has the newest values now. They are kept for the next start. */
    @Synchronized
    private fun arrived(config: FirebaseRemoteConfig) {
        if (allowed != true) return
        val sent = Remote.entries.associateWith { key -> config.getValue(key.key).takeIf { it.source == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE }?.asString() }
        copy.edit { sent.forEach { (key, text) -> if (text != null) putString(key.key, text) else remove(key.key) } }
        strictArrived(RemoteValues.read { DebugTools.json(it) ?: sent[it] }.strict)
    }

    @Synchronized
    private fun whenAllowed(work: Services.() -> Unit) {
        if (allowed == false) return
        val now = services
        if (allowed == true && now != null) now.work() else if (!failed) waiting += work
    }

    override fun send(event: Event) {
        // Only for tests on an emulator; it shows what would be sent.
        if (BuildConfig.DEBUG) Log.d("Growth", event.toString())
        whenAllowed { analytics.logEvent(event.name, Bundle().apply { event.params.forEach { (key, value) -> putString(key, value.id) } }) }
    }

    override fun describe(property: UserProperty, value: Name) = whenAllowed { analytics.setUserProperty(property.id, value.id) }

    private fun use(new: RemoteValues) {
        values = new
        strict.value = new.strict
    }

    /** Only switching it off counts at once. Also called from the debug menu. */
    fun strictArrived(new: StrictOnline) { if (!new.enabled) strict.value = new }

    override suspend fun ready() = known.await()
}
