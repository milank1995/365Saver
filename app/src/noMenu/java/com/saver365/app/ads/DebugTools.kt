package com.saver365.app.ads

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.review.ReviewManager
import com.google.android.ump.ConsentDebugSettings
import com.saver365.app.growth.Remote

/** Builds without the debug menu: nothing is forced. */
object DebugTools {
    const val skipDays = false
    val forced: Forced? = null
    val minVersion: Long? = null
    fun reviews(context: Context): ReviewManager? = null
    fun updates(context: Context): AppUpdateManager? = null
    fun load(context: Context) = Unit
    const val slowStartMs = 0L
    fun json(key: Remote): String? = null
    fun consentSettings(context: Context): ConsentDebugSettings? = null
    fun entry(modifier: Modifier): Modifier = modifier
    @Composable fun Menu() = Unit
}
