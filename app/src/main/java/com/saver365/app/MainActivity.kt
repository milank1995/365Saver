package com.saver365.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import com.saver365.app.ads.OpenedFrom
import com.saver365.app.growth.Event
import com.saver365.app.reminder.Reminder
import com.saver365.app.ui.App
import com.saver365.app.ui.AppViewModel
import com.saver365.app.ui.ProvideTexts
import com.saver365.app.widget.TodayWidget
import java.time.LocalDate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

/** AppCompatActivity is needed to store the language on Android 12 and older. */
class MainActivity : AppCompatActivity() {
    private val viewModel: AppViewModel by viewModels()
    private val app: SaverApp get() = application as SaverApp
    private val updateScreen = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    private var configuration by mutableStateOf(Configuration())

    /** Midnight, or a new date or time zone, while the app is open. Android sends the tick once a minute. */
    private val clock = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (viewModel.today == LocalDate.now()) return
            viewModel.refreshDate()
            app.refreshWidget()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        StartTimes.mark("window starts")
        // The page is behind both bars; the theme sets the colour of their icons.
        val clear = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(clear, clear)
        super.onCreate(savedInstanceState)
        StartTimes.mark("window created")
        if (!viewModel.opened) viewModel.from = openedFrom(savedInstanceState != null)
        app.wasOpen = true
        if (savedInstanceState == null) cameFrom(intent)
        StartTimes.mark("view model made")
        show(resources.configuration)
        // Android's own first picture has the same plain colour as ours. It goes away at once, without moving.
        if (Build.VERSION.SDK_INT >= 31) splashScreen.setOnExitAnimationListener { it.remove() }
        lifecycleScope.launch { viewModel.openApp(this@MainActivity) }
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.watchInternet() } }
        setContent { ProvideTexts(configuration, app.pickedLanguage) { App(viewModel) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        cameFrom(intent)
    }

    /** Opening the app again from the list of recent apps brings the old intent back; that does not count. */
    private fun fromHistory(intent: Intent) = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

    private fun openedFrom(restored: Boolean): OpenedFrom = when {
        restored || app.wasOpen -> OpenedFrom.BACK
        fromHistory(intent) -> OpenedFrom.ICON
        intent.getBooleanExtra(Reminder.EXTRA_OPENED, false) -> OpenedFrom.REMINDER
        intent.getBooleanExtra(TodayWidget.EXTRA_OPENED, false) -> OpenedFrom.WIDGET
        else -> OpenedFrom.ICON
    }

    private fun cameFrom(intent: Intent) {
        if (!fromHistory(intent) && intent.getBooleanExtra(Reminder.EXTRA_OPENED, false)) app.growth.send(Event.reminderOpened)
        // For check 8 in design/GROWTH_SPEC.md. Only the build type "check" has it.
        if (BuildConfig.TEST_CRASH && intent.getBooleanExtra("test_crash", false)) throw IllegalStateException("Test crash")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        show(newConfig)
        app.refreshWidget()
    }

    private fun show(config: Configuration) {
        configuration = Configuration(config)
        // Android has the picked language now; from here on its own setting counts.
        if (config.locales[0].toLanguageTag() == app.pickedLanguage) app.pickedLanguage = null
    }

    override fun onStart() {
        super.onStart()
        val changes = IntentFilter(Intent.ACTION_TIME_TICK).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, clock, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDate()
        lifecycleScope.launch { viewModel.checkUpdate(updateScreen) }
        lifecycleScope.launch { viewModel.keepReminder() }
    }

    /** Android can redraw the whole app when it stores a language, so that waits until the app is out of sight. */
    override fun onStop() {
        super.onStop()
        unregisterReceiver(clock)
        app.pickedLanguage?.let { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it)) }
        app.refreshWidget() // The home screen comes next; the language may have been changed in the phone settings.
    }
}
