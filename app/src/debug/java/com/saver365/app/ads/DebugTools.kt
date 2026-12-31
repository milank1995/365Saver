package com.saver365.app.ads

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.testing.FakeReviewManager
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.UserMessagingPlatform
import com.saver365.app.growth.Remote

/** The debug menu: hold the version line at the end of Settings. Only in the debug build, and in English only. Choices count from the next start. */
object DebugTools {
    private lateinit var store: SharedPreferences
    private var open by mutableStateOf(false)
    private var changes by mutableIntStateOf(0)

    fun load(context: Context) { store = context.getSharedPreferences("debug_menu", Context.MODE_PRIVATE) }

    private fun choice(key: String): String = store.getString(key, null) ?: Lines.first { it.key == key }.values.first()

    val skipDays: Boolean get() = choice("days") == "skip"
    val forced: Forced? get() = when (choice("answer")) { "no ad" -> Forced.NO_AD; "error" -> Forced.ERROR; "no answer" -> Forced.NO_ANSWER; else -> null }

    fun isOn(key: Remote): Boolean? = when {
        key == Remote.ADS_ENABLED -> choice("ads") == "on"
        key.key == "ads_banner_" + choice("without") -> false
        else -> null
    }

    fun consentSettings(context: Context): ConsentDebugSettings? {
        val region = when (choice("region")) {
            "EEA" -> ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA
            "elsewhere" -> ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_OTHER
            else -> return null
        }
        return ConsentDebugSettings.Builder(context).setDebugGeography(region).build()
    }

    val minVersion: Long? get() = if (choice("store") == "demanded update") Long.MAX_VALUE else null

    /** Google's own stand-in. It shows no window; the log tells that it was called. */
    fun reviews(context: Context): ReviewManager? = if (choice("store") != "rating") null else object : ReviewManager by FakeReviewManager(context) {
        private val fake = FakeReviewManager(context)
        override fun requestReviewFlow() = fake.requestReviewFlow()
        override fun launchReviewFlow(activity: Activity, info: ReviewInfo): Task<Void> {
            Log.d("Store", "Rating question")
            return fake.launchReviewFlow(activity, info)
        }
    }

    /** An update that is accepted and loaded by itself after some seconds. */
    fun updates(context: Context): AppUpdateManager? {
        val type = when (choice("store")) { "optional update" -> AppUpdateType.FLEXIBLE; "demanded update" -> AppUpdateType.IMMEDIATE; else -> return null }
        val fake = FakeAppUpdateManager(context)
        fake.setUpdateAvailable(1_000_000, type)
        Handler(Looper.getMainLooper()).postDelayed({
            Log.d("Store", "Offer visible: ${fake.isConfirmationDialogVisible}, demand visible: ${fake.isImmediateFlowVisible}")
            if (fake.isConfirmationDialogVisible) { fake.userAcceptsUpdate(); fake.downloadStarts(); fake.downloadCompletes() }
        }, 6000)
        return fake
    }

    fun entry(modifier: Modifier): Modifier = modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { open = true }) }

    private class Line(val key: String, val title: String, vararg val values: String)

    private val Lines = listOf(
        Line("ads", "Ads", "off", "on"),
        Line("days", "7 saved days first", "needed", "skip"),
        Line("region", "Consent test region", "real", "EEA", "elsewhere"),
        Line("answer", "Answer to a request", "real", "no ad", "error", "no answer"),
        Line("store", "Google Play", "real", "rating", "optional update", "demanded update"),
        Line("without", "Page without banner", "none", "today", "calendar", "progress", "goal", "settings"),
    )

    @Composable
    fun Menu() {
        if (!open) return
        val context = LocalContext.current
        changes // Draws again after every tap.
        Dialog({ open = false }) {
            Column(Modifier.background(Color.White).verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text("Debug menu", color = Color.Black, fontSize = 18.sp)
                Lines.forEach { line ->
                    Row(line.title + ": " + choice(line.key)) {
                        store.edit { putString(line.key, line.values[(line.values.indexOf(choice(line.key)) + 1) % line.values.size]) }
                        changes++
                    }
                }
                Row("Forget the consent answer") { UserMessagingPlatform.getConsentInformation(context).reset() }
                Row("Restart the app now") {
                    store.edit(commit = true) {}
                    context.startActivity(Intent.makeRestartActivityTask(context.packageManager.getLaunchIntentForPackage(context.packageName)!!.component))
                    Runtime.getRuntime().exit(0)
                }
            }
        }
    }

    @Composable
    private fun Row(text: String, onClick: () -> Unit) =
        Text(text, Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 12.dp), color = Color.Black)
}
