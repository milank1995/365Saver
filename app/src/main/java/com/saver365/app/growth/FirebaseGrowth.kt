package com.saver365.app.growth

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.saver365.app.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

/** The manifest switches all collection off, so nothing leaves the phone before [allow] was called with true. Debug builds never send. */
class FirebaseGrowth(context: Context) : Growth {
    private val analytics = FirebaseAnalytics.getInstance(context)
    private val crashes = FirebaseCrashlytics.getInstance()
    private val config = FirebaseRemoteConfig.getInstance()

    private var allowed: Boolean? = null

    /** What happened while the settings were still being read. */
    private val waiting = mutableListOf<() -> Unit>()

    private val known = CompletableDeferred<Unit>()
    @Volatile private var values: Map<Remote, Any> = emptyMap()

    @Synchronized
    override fun allow(on: Boolean) {
        val now = on && BuildConfig.SENDS_USAGE
        val before = allowed
        if (now == before) return
        allowed = now
        analytics.setAnalyticsCollectionEnabled(now)
        crashes.setCrashlyticsCollectionEnabled(now)
        if (now) {
            waiting.forEach { it() }
            loadValues()
        } else {
            // What was kept for later must not go out when the switch comes back on.
            crashes.deleteUnsentReports()
            if (before == true) analytics.resetAnalyticsData()
            known.complete(Unit)
        }
        waiting.clear()
    }

    @Synchronized
    private fun whenAllowed(work: () -> Unit) {
        when (allowed) {
            null -> waiting += work
            true -> work()
            false -> Unit
        }
    }

    override fun send(event: Event) {
        // Only for tests on an emulator; it shows what would be sent.
        if (BuildConfig.DEBUG) Log.d("Growth", event.toString())
        whenAllowed { analytics.logEvent(event.name, Bundle().apply { event.params.forEach { (key, value) -> putString(key, value.id) } }) }
    }

    override fun describe(property: UserProperty, value: Name) = whenAllowed { analytics.setUserProperty(property.id, value.id) }

    /** What the phone has from last time counts now. What is fetched now counts from the next start, so nothing changes while the app is open. */
    private fun loadValues() {
        Dispatchers.IO.asExecutor().execute {
            runCatching {
                if (!known.isCompleted) {
                    values = Remote.entries.mapNotNull { key ->
                        val value = config.getValue(key.key)
                        if (value.source != FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) return@mapNotNull null
                        // A value of the wrong kind is ignored.
                        runCatching { key to if (key.default is Boolean) value.asBoolean() else value.asLong() }.getOrNull()
                    }.toMap()
                }
            }
            known.complete(Unit)
            runCatching { config.fetchAndActivate() }
        }
    }

    override suspend fun ready() = known.await()
    override fun isOn(key: Remote): Boolean = (values[key] ?: key.default) as Boolean
    override fun number(key: Remote): Long = (values[key] ?: key.default) as Long
}
