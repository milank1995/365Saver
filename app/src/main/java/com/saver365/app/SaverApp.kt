package com.saver365.app

import android.app.Application
import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.work.Configuration
import com.saver365.app.ads.DebugTools
import com.saver365.app.data.Repository
import com.saver365.app.data.SaverDb
import com.saver365.app.data.SettingsStore
import com.saver365.app.growth.DayKind
import com.saver365.app.growth.Event
import com.saver365.app.growth.FirebaseGrowth
import com.saver365.app.growth.Growth
import com.saver365.app.growth.NoGrowth
import com.saver365.app.growth.PlaceName
import com.saver365.app.growth.lostStreakAt
import com.saver365.app.growth.newMilestones
import com.saver365.app.growth.sharesUsage
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Stats
import com.saver365.app.widget.TodayWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val WIDGET_AFTER_MS = 3000L

class SaverApp : Application(), Configuration.Provider {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Picked on the language page and not stored by Android yet. */
    var pickedLanguage: String? by mutableStateOf(null)

    /** A page was open since the app is in memory. */
    var wasOpen = false

    val repository: Repository by lazy {
        Repository(
            dao = SaverDb.open(this).dao(),
            store = SettingsStore(this),
            phoneCountry = Resources.getSystem().configuration.locales[0].country,
        )
    }

    val growth: Growth by lazy { runCatching<Growth> { FirebaseGrowth(this) }.getOrElse { NoGrowth() } }

    /** Only the ads SDK uses WorkManager. It starts when it is needed and not with the app. */
    override fun getWorkManagerConfiguration(): Configuration = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        StartTimes.mark("app starts")
        reportEarlyCrashes()
        DebugTools.load(this)
        // Read while Android still makes the window. The page then finds the database open.
        scope.launch { repository.challenge.first() }
        scope.launch {
            repository.settings.map { sharesUsage(it, repository.phoneCountry) }.distinctUntilChanged().collect { growth.allow(it) }
        }
        // The widget follows every change to the savings or the country.
        scope.launch {
            delay(WIDGET_AFTER_MS) // At a start it only says again what it says already.
            repository.challenge.collect { TodayWidget.refresh(this@SaverApp) }
        }
    }

    /** Firebase starts after the first page. When the app stops before that, it is started just for the report. */
    private fun reportEarlyCrashes() {
        val android = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Crashlytics has now put itself in front of this handler. It writes its report and then calls it again.
            val next = if (runCatching { growth.begin() }.getOrDefault(false)) Thread.getDefaultUncaughtExceptionHandler() else android
            next?.uncaughtException(thread, error)
        }
    }

    /** Reports a day that was just saved, in the app or from the reminder. [after] already has it. */
    suspend fun reportSaved(after: Challenge, index: Int) {
        val today = after.indexOf(LocalDate.now())
        val place = after.days[index].place ?: return
        growth.send(Event.daySaved(if (index == today) DayKind.TODAY else DayKind.LATE, PlaceName.of(place)))
        // Decided while the settings are being written, so that two saves at once do not report the same thing.
        var reached = emptyList<Pair<String, Event>>()
        repository.updateSettings { s ->
            reached = newMilestones(Stats(after, today), index, s.counted)
            s.copy(counted = s.counted + reached.map { it.first })
        }
        reached.forEach { (_, event) -> growth.send(event) }
    }

    /** Reports once that a streak of three or more days ended. */
    suspend fun reportLostStreak(challenge: Challenge) {
        val missed = lostStreakAt(Stats(challenge, challenge.indexOf(LocalDate.now()))) ?: return
        var isNew = false
        repository.updateSettings { s ->
            isNew = missed > s.lostStreakOn
            if (isNew) s.copy(lostStreakOn = missed) else s
        }
        if (isNew) growth.send(Event.streakLost)
    }

    fun refreshWidget() { scope.launch { TodayWidget.refresh(this@SaverApp) } }
}
