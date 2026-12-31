package com.saver365.app.growth

/** The only way to Firebase. Screens and the view model know nothing else, and tests use a fake. Nothing here may throw or make the app wait. */
interface Growth {
    /** Follows the switch "Share usage data". Until the first call nothing is sent. */
    fun allow(on: Boolean)
    fun send(event: Event)
    fun describe(property: UserProperty, value: Name)
    /** Returns when the values of Remote Config that this phone has are known. Reads only the phone, never waits for the internet. */
    suspend fun ready()
    fun isOn(key: Remote): Boolean
    fun number(key: Remote): Long
}

/** Used when Firebase cannot start, and in the tests. */
open class NoGrowth : Growth {
    override fun allow(on: Boolean) = Unit
    override fun send(event: Event) = Unit
    override fun describe(property: UserProperty, value: Name) = Unit
    override suspend fun ready() = Unit
    override fun isOn(key: Remote): Boolean = key.default as Boolean
    override fun number(key: Remote): Long = key.default as Long
}
