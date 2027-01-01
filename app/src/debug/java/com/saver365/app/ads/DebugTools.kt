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
import com.saver365.app.SaverApp
import com.saver365.app.growth.FirebaseGrowth
import com.saver365.app.growth.OWN_UNITS
import com.saver365.app.growth.Remote
import com.saver365.app.growth.StrictOnline

/** The debug menu: hold the version line at the end of Settings. Only in the debug build, and in English only. Choices count from the next start. */
object DebugTools {
    private lateinit var store: SharedPreferences
    private var open by mutableStateOf(false)
    private var changes by mutableIntStateOf(0)

    fun load(context: Context) { store = context.getSharedPreferences("debug_menu", Context.MODE_PRIVATE) }

    private fun choice(key: String): String = store.getString(key, null) ?: Lines.first { it.key == key }.values.first()

    val skipDays: Boolean get() = choice("days") == "skip"
    val forced: Forced? get() = when (choice("answer")) { "no ad" -> Forced.NO_AD; "error" -> Forced.ERROR; "no answer" -> Forced.NO_ANSWER; else -> null }

    val slowStartMs: Long get() = if (choice("start") == "slow") 4000 else 0

    /** What takes the place of Firebase. A test script can store any text under `json_` and the key; that wins over the menu. */
    fun json(key: Remote): String? = store.getString("json_" + key.key, null) ?: when (choice("json")) {
        "broken" -> "{ \"ads_enabled\": true, \"enabled\": tr"
        "empty" -> "{}"
        "wrong types" -> WrongTypes
        else -> when (key) {
            Remote.ADS -> ads(choice("ads"))
            Remote.APP -> null
            Remote.ANNOUNCEMENT -> if (choice("announcement") == "off") null else
                """{"active":true,"id":"${choice("announcement")}","title":{"en":"Hello","hi":"नमस्ते"},"message":{"en":"This is a test.","hi":"यह एक टेस्ट है।","hi-Latn":"Yeh ek test hai."}}"""
            Remote.STRICT -> choice("strict").let { if (it == "off") null else """{"enabled":true,"mode":"$it"}""" }
        }
    }

    private const val WrongTypes = """{"ads_enabled":"yes","min_saved_days":"7","click_cap":[2,3],"calendar_bottom_banner":true,"splash_appopen":{"enabled":1,"load_timeout_ms":"fast"},
        "min_version_code":"new","review_enabled":0,"active":"true","id":5,"title":"Hello","enabled":"true","mode":7,"offline_days_allowed":null}"""

    private fun ads(which: String): String? {
        if (which == "off") return null
        fun on(name: String) = which == name || which.startsWith("all")
        // With "own units" every page has another unit id. With "foreign unit" they belong to somebody else, so the built-in one counts.
        fun unit(n: Int) = when (which) { "all, own units" -> OWN_UNITS + n; "all, foreign unit" -> "ca-app-pub-1111111111111111/$n"; else -> "" }
        val banners = listOf("today", "calendar", "progress", "goal", "setting").mapIndexed { n, page -> """"${page}_bottom_banner":{"enabled":${on(page)},"unit_id":"${unit(n)}"}""" }
        return """{"ads_enabled":true,"app_open_ads_enabled":true,${banners.joinToString(",")},
            "smaller_amount_rewarded":{"enabled":${on("video")}},"splash_appopen":{"enabled":${on("splash")}}}"""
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
        Line("ads", "Ads", "off", "all", "today", "calendar", "progress", "goal", "setting", "video", "splash", "all, own units", "all, foreign unit"),
        Line("json", "Settings from Firebase", "as chosen here", "broken", "empty", "wrong types"),
        Line("strict", "Strict online", "off", "medium", "hard"),
        Line("announcement", "Announcement", "off", "test-1", "test-2"),
        Line("start", "Start of the app", "normal", "slow"),
        Line("days", "Saved days first", "needed", "skip"),
        Line("region", "Consent test region", "real", "EEA", "elsewhere"),
        Line("answer", "Answer to a request", "real", "no ad", "error", "no answer"),
        Line("store", "Google Play", "real", "rating", "optional update", "demanded update"),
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
                Row("Firebase says now: strict online off") { ((context.applicationContext as SaverApp).growth as? FirebaseGrowth)?.strictArrived(StrictOnline()) }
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
