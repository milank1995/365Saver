package com.saver365.app.growth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The only way to Firebase. Screens and the view model know nothing else, and tests use a fake. Nothing here may throw or make the app wait. */
interface Growth {
    /** Follows the switch "Share usage data". Until the first call nothing is sent. */
    fun allow(on: Boolean)
    /** Starts Firebase, which takes a while: after the first page, and not on the main thread. True when it was started by this call. */
    fun begin(): Boolean
    fun send(event: Event)
    fun describe(property: UserProperty, value: Name)
    /** Returns when the values of Remote Config that this phone has are known. Reads only the phone, never waits for the internet. */
    suspend fun ready()
    /** The values of this start. New ones count from the next start. */
    val values: RemoteValues
    /** The one value that can change while the app is open: once it is switched off in Firebase it helps at once. */
    val strict: StateFlow<StrictOnline>
}

/** Used when Firebase cannot start, and in the tests. */
open class NoGrowth : Growth {
    override fun allow(on: Boolean) = Unit
    override fun begin() = false
    override fun send(event: Event) = Unit
    override fun describe(property: UserProperty, value: Name) = Unit
    override suspend fun ready() = Unit
    override val values = RemoteValues()
    override val strict = MutableStateFlow(values.strict)
}
