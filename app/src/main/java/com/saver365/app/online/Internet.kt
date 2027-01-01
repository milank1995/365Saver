package com.saver365.app.online

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.saver365.app.data.PhoneNotes
import com.saver365.app.growth.StrictMode
import com.saver365.app.growth.StrictOnline
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach

private const val DAY = 86_400_000L

/** Whether the app has to ask for internet now. [lastOnline] is 0 when it is not known, and lies in the future when the clock was set back; both lock nobody out. */
fun mustAsk(strict: StrictOnline, online: Boolean, lastOnline: Long, now: Long): Boolean = when {
    !strict.enabled || online -> false
    strict.mode == StrictMode.HARD -> true
    lastOnline == 0L || now < lastOnline -> false
    else -> now - lastOnline >= strict.offlineDaysAllowed * DAY
}

/** Internet means a connection that Android has checked, not only a Wi-Fi that is switched on. */
class Internet(context: Context, private val notes: PhoneNotes) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    fun isThere(): Boolean = runCatching { manager.getNetworkCapabilities(manager.activeNetwork).isChecked() }.getOrDefault(false)

    private fun NetworkCapabilities?.isChecked() = this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

    /** Remembers the time when there is internet. The first time without it starts the count as well. */
    fun remember(there: Boolean = isThere()) { if (there || notes.lastOnline == 0L) notes.lastOnline = System.currentTimeMillis() }

    /** Follows the connection while somebody listens. */
    val there: Flow<Boolean> = callbackFlow {
        var before = isThere()
        trySend(before)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, now: NetworkCapabilities) = tell(now.isChecked())
            override fun onLost(network: Network) = tell(false)
            private fun tell(now: Boolean) {
                // Until this moment there was internet.
                if (before && !now) remember(there = true)
                before = now
                trySend(now)
            }
        }
        val listens = runCatching { manager.registerDefaultNetworkCallback(callback) }.isSuccess
        awaitClose { if (listens) manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged().onEach { remember(it) }

    fun mustAsk(strict: StrictOnline): Boolean = mustAsk(strict, isThere(), notes.lastOnline, System.currentTimeMillis())

    /** Lets Android check the connection again. */
    fun checkAgain() { runCatching { manager.activeNetwork?.let { manager.reportNetworkConnectivity(it, true) } } }
}
