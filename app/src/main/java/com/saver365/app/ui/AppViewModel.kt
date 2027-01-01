package com.saver365.app.ui

import com.saver365.app.logic.STANDARD_PLANS
import android.app.Activity
import android.app.Application
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.os.bundleOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.saver365.app.R
import com.saver365.app.SaverApp
import com.saver365.app.StartTimes
import com.saver365.app.ads.Ads
import com.saver365.app.ads.AppOpen
import com.saver365.app.ads.DebugTools
import com.saver365.app.ads.OpenedFrom
import com.saver365.app.data.BadBackupException
import com.saver365.app.data.Backup
import com.saver365.app.data.BackupFile
import com.saver365.app.data.CardColor
import com.saver365.app.growth.Event
import com.saver365.app.growth.FileKind
import com.saver365.app.growth.GoalName
import com.saver365.app.growth.Growth
import com.saver365.app.growth.OnOffName
import com.saver365.app.growth.OwnAmount
import com.saver365.app.growth.PlanName
import com.saver365.app.growth.ShareMode
import com.saver365.app.growth.StartName
import com.saver365.app.growth.StrictMode
import com.saver365.app.data.GoalKind
import com.saver365.app.data.NewerBackupException
import com.saver365.app.data.PhoneNotes
import com.saver365.app.data.Settings
import com.saver365.app.data.ThemeMode
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.CUSTOM_MAX
import com.saver365.app.logic.CUSTOM_MIN
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Countries
import com.saver365.app.logic.Country
import com.saver365.app.logic.Csv
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Entry
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.Money
import com.saver365.app.logic.Place
import com.saver365.app.logic.StartRules
import com.saver365.app.logic.Stats
import com.saver365.app.online.Internet
import com.saver365.app.reminder.Reminder
import com.saver365.app.store.Review
import com.saver365.app.store.Updates
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

/** The total on the Today page runs for about a second before anything else comes up. */
private const val CELEBRATE_AFTER_MS = 1700L

/** Should reading the phone ever hang, the app opens without ads. */
private const val VALUES_WITHIN_MS = 1000L

/** Firebase, ads and the question for updates start this long after the page can be used, so that the first touch is smooth. */
private const val REST_AFTER_MS = 300L

/** Where the user was, in the saved state of the app. */
private const val PLACE = "place"

enum class Screen { TODAY, CALENDAR, PROGRESS, GOAL, SETTINGS, LANGUAGE, COUNTRY, START, PLAN, CHANGE_PLAN, SHARE, WIDGET }

/** Panels that slide up, and the few dialogs that stop the user in the centre. */
sealed interface Panel {
    data object CustomPlan : Panel
    data class DayInfo(val index: Int) : Panel
    /** What was really saved on a day, instead of the amount of its card. */
    data class ChangeAmount(val index: Int) : Panel
    data class AddEntry(val withdraw: Boolean) : Panel
    /** A [new] goal only needs its amount; an existing one can also become another kind of goal. */
    data class EditGoal(val kind: GoalKind, val new: Boolean) : Panel
    data object RemoveGoal : Panel
    data object ReminderTime : Panel
    data object ThemeChoice : Panel
    data object AutomaticBackup : Panel
    data object LighterPlan : Panel
    data object UpdateReady : Panel
    /** Written in Firebase. Plain text. */
    data class Announcement(val title: String, val message: String) : Panel
    data class RemoveDay(val index: Int) : Panel
    data class RemoveEntry(val entry: Entry) : Panel
    data object ReplaceChallenge : Panel
    data class DaysReached(val days: Int) : Panel
    data object GoalReached : Panel
    data object DeleteAll : Panel
    data class RestoreBackup(val backup: Backup) : Panel
    data object HowItWorks : Panel
    /** Three lines about one of the four main pages. */
    data class Help(val page: Screen) : Panel
    data object Privacy : Panel
}

private val PlainPanels = listOf(
    Panel.CustomPlan, Panel.ReminderTime, Panel.ThemeChoice, Panel.AutomaticBackup, Panel.LighterPlan, Panel.ReplaceChallenge, Panel.DeleteAll, Panel.HowItWorks, Panel.Privacy,
)

/** Null for a panel that does not come back after Android closed the app: it belongs to a moment that is over. */
fun panelToText(panel: Panel): String? = when (panel) {
    is Panel.DayInfo -> "DayInfo ${panel.index}"
    is Panel.ChangeAmount -> "ChangeAmount ${panel.index}"
    is Panel.Help -> "Help ${panel.page.name}"
    is Panel.AddEntry -> "AddEntry ${panel.withdraw}"
    is Panel.EditGoal -> "EditGoal ${panel.kind.name} ${panel.new}"
    in PlainPanels -> panel.toString()
    else -> null
}

fun panelFromText(text: String): Panel? {
    val words = text.split(" ")
    return when (words[0]) {
        "DayInfo" -> words.getOrNull(1)?.toIntOrNull()?.let(Panel::DayInfo)
        "ChangeAmount" -> words.getOrNull(1)?.toIntOrNull()?.let(Panel::ChangeAmount)
        "Help" -> Screen.entries.find { it.name == words.getOrNull(1) }?.let(Panel::Help)
        "AddEntry" -> Panel.AddEntry(words.getOrNull(1) == "true")
        "EditGoal" -> GoalKind.entries.find { it.name == words.getOrNull(1) }?.let { Panel.EditGoal(it, words.getOrNull(2) == "true") }
        else -> PlainPanels.find { it.toString() == text }
    }
}

class Message(@param:StringRes val text: Int, vararg val args: Any)

/** The challenge that is being set up, before it is started. */
data class Draft(val start: LocalDate, val thisYearOnly: Boolean, val seed: Long) {
    val order: List<Int> = Engine.buildOrder(Engine.lengthOf(start, thisYearOnly), seed)
    val end: LocalDate get() = start.plusDays(order.size - 1L)
}

/** Standard plan or a typed amount. */
data class PlanChoice(val standard: Int? = BASE_MAX, val typed: String = "") {
    fun maxUnits(money: Money): Int? = standard ?: customUnits(money)

    /** What was typed, also while a standard plan is chosen. Null when it is not a valid maximum. */
    fun customUnits(money: Money): Int? = typedUnits(money)?.takeIf { it in CUSTOM_MIN..CUSTOM_MAX }?.toInt()

    private fun typedUnits(money: Money): Long? {
        val unit = money.country.unitMinor
        return ((money.parse(typed) ?: return null) + unit / 2) / unit
    }

    /** Why there is no valid maximum: -1 too small, 1 too large, 0 when nothing or no amount was typed. */
    fun wrongBy(money: Money): Int {
        val units = typedUnits(money)
        return when {
            units != null -> if (units < CUSTOM_MIN) -1 else if (units > CUSTOM_MAX) 1 else 0
            typed.any { it == '0' } && typed.all { it in "0.," } -> -1
            typed.length > 10 && typed.all(Char::isDigit) -> 1
            else -> 0
        }
    }

    /** The same plan in the money of another country. */
    fun moved(from: Money, to: Money) = copy(typed = customUnits(from)?.let { to.input(it * to.country.unitMinor) }.orEmpty())

    companion object {
        /** For a running challenge. [own] is its own plan, which keeps its box while another one counts. */
        fun of(now: Int, own: Int?, money: Money) = PlanChoice(now.takeIf { it in STANDARD_PLANS }, own?.let { money.input(it * money.country.unitMinor) }.orEmpty())
    }
}

data class UiState(val settings: Settings, val country: Country, val challenge: Challenge?) {
    val money = Money(country)
}

class AppViewModel(app: Application, saved: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = (app as SaverApp).repository
    val growth: Growth = (app as SaverApp).growth
    val phoneCountry: String get() = repository.phoneCountry
    private val notes = PhoneNotes(app)
    private val internet = Internet(app, notes)
    val ads = Ads(app, growth, notes, internet)
    private val splashAd = AppOpen(app, ads)
    val review = Review(growth, notes)
    val updates = Updates(app, growth, notes) { updateReady() }

    private val reviewChannel = Channel<Unit>(Channel.CONFLATED)
    /** The moment for the rating question. */
    val reviews = reviewChannel.receiveAsFlow()

    /** Null while the saved data is being read. */
    val state = combine(repository.settings, repository.challenge) { settings, challenge ->
        UiState(settings, repository.country(settings), challenge)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var today: LocalDate by mutableStateOf(LocalDate.now())
        private set
    var panel: Panel? by mutableStateOf(null)
    var monthOffset by mutableIntStateOf(0)
    /** The hint on the chart goes away once it was used. */
    var chartUsed by mutableStateOf(false)
    var draft by mutableStateOf(newDraft())
        private set
    var choice by mutableStateOf(PlanChoice())

    /** The choice of goals is open although there is a goal, which stays until the new one is saved. */
    var pickGoal by mutableStateOf(false)

    private var stack by mutableStateOf(listOf(Screen.TODAY))
    val screen: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    init {
        saved.get<Bundle>(PLACE)?.let(::comeBackTo)
        saved.setSavedStateProvider(PLACE, ::whereWeAre)
    }

    /** Android closes apps in the background when it needs memory. The user then finds the same page again. */
    private fun whereWeAre() = bundleOf(
        "pages" to stack.map { it.name }.toTypedArray(), "panel" to panel?.let(::panelToText), "month" to monthOffset, "chartUsed" to chartUsed, "firstPlayed" to firstPlayed, "pickGoal" to pickGoal,
        "start" to draft.start.toEpochDay(), "thisYearOnly" to draft.thisYearOnly, "seed" to draft.seed, "standard" to (choice.standard ?: 0), "typed" to choice.typed,
    )

    private fun comeBackTo(place: Bundle) {
        val pages = place.getStringArray("pages").orEmpty().mapNotNull { name -> Screen.entries.find { it.name == name } }
        if (pages.firstOrNull() == Screen.TODAY) stack = pages
        panel = place.getString("panel")?.let(::panelFromText)
        monthOffset = place.getInt("month")
        chartUsed = place.getBoolean("chartUsed")
        pickGoal = place.getBoolean("pickGoal")
        firstPlayed = place.getBoolean("firstPlayed")
        val start = LocalDate.ofEpochDay(place.getLong("start"))
        if (start >= today) draft = Draft(start, place.getBoolean("thisYearOnly"), place.getLong("seed"))
        choice = PlanChoice(place.getInt("standard").takeIf { it > 0 }, place.getString("typed").orEmpty())
    }

    // The start of the app

    /** How the app was opened. Set before anything is drawn. */
    var from = OpenedFrom.ICON
    /** The theme from last time, until the settings are read. */
    val firstTheme: ThemeMode = notes.theme
    fun rememberTheme(theme: ThemeMode) { if (notes.theme != theme) notes.theme = theme }

    /** The first page is drawn, still below the first picture. */
    var pageReady by mutableStateOf(false)
        private set
    /** The first page may be shown. */
    var opened by mutableStateOf(false)
        private set
    /** The first picture is gone. */
    var splashGone by mutableStateOf(false)
    /** The picture on the first page plays only once. */
    var firstPlayed = false
    private val played = CompletableDeferred<Unit>()

    /** The animation has ended; from now on the picture only waits. */
    fun splashPlayed() { played.complete(Unit) }

    private val pictureShown = CompletableDeferred<Unit>()

    /** The window has been drawn once. From now on the sizes of Android's bars are known, which the page needs for its first frame. */
    fun pictureShown() { pictureShown.complete(Unit) }

    /** Strict online: everything is covered until there is internet. */
    var blocked by mutableStateOf(false)
        private set

    /** Nothing lies over the page, so something may come up by itself. */
    private val free: Boolean get() = panel == null && !blocked

    /** Waits for what is stored on the phone and, when it is switched on, for internet and the ad at the start. */
    suspend fun openApp(activity: Activity) {
        ads.attach(activity)
        if (opened) return startRest(activity)
        val began = SystemClock.elapsedRealtime()
        val s = state.first { it != null }
        StartTimes.mark("savings read")
        withTimeoutOrNull(VALUES_WITHIN_MS) { growth.ready() }
        StartTimes.mark("settings of Firebase read")
        delay(DebugTools.slowStartMs)
        internet.remember()
        if (internet.mustAsk(growth.strict.value)) block()
        snapshotFlow { blocked }.first { !it }
        ads.open(activity, s?.challenge?.let { Stats(it, it.indexOf(today)).savedIndices.size }, from)
        pictureShown.await()
        pageReady = true
        val place = growth.values.ads.splash
        val ad = if (ads.maySplashAd()) splashAd.load(place, until = began + place.loadTimeoutMs) else null
        played.await()
        StartTimes.mark("animation over")
        if (ad != null && !blocked && splashAd.show(activity, ad)) {
            notes.splashAds.add(LocalDate.now().toEpochDay())
            splashGone = true
        }
        opened = true
        startRest(activity)
    }

    /** Everything that the first page does not need. */
    private suspend fun startRest(activity: Activity) {
        snapshotFlow { splashGone }.first { it }
        activity.reportFullyDrawn()
        delay(REST_AFTER_MS)
        ads.pageShown(activity)
        withContext(Dispatchers.IO) { growth.begin() }
        StartTimes.mark("Firebase started")
    }

    /** Runs while the app is in front. Short gaps in the connection are not noticed, and a save that has begun is finished first. */
    suspend fun watchInternet() = growth.strict.collectLatest { strict ->
        blocked = blocked && strict.enabled
        if (!strict.enabled) return@collectLatest
        internet.there.collectLatest { online ->
            if (online) blocked = false
            else if (!blocked && internet.mustAsk(strict)) {
                if (opened && strict.mode == StrictMode.HARD) delay(strict.graceSeconds * 1000L)
                job?.join()
                block()
            }
        }
    }

    private fun block() {
        if (blocked) return
        blocked = true
        growth.send(Event.offlineBlocked(growth.strict.value.mode))
    }

    fun tryInternetAgain() {
        internet.checkAgain()
        if (!internet.mustAsk(growth.strict.value)) blocked = false
    }

    /** A message from Firebase, once for each id. Not in a start that begins with the setup. */
    suspend fun announce(language: String) {
        val new = growth.values.announcement
        val title = new.title.of(language)
        val message = new.message.of(language)
        if (state.value?.challenge == null || !new.active || new.id == notes.announced || title.isEmpty() && message.isEmpty()) return
        do {
            snapshotFlow { splashGone && free }.first { it }
            delay(600)
        } while (!free)
        notes.announced = new.id
        panel = Panel.Announcement(title, message)
    }

    private val messageChannel = Channel<Message>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private val buzzChannel = Channel<Buzz>(Channel.BUFFERED)
    val buzzes = buzzChannel.receiveAsFlow()

    private fun buzz(kind: Buzz, settings: Settings) { if (settings.vibration) buzzChannel.trySend(kind) }

    private val moments = mutableSetOf<Moment>()

    /** True once after the [moment] happened. */
    fun take(moment: Moment): Boolean = moments.remove(moment)

    suspend fun checkUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        snapshotFlow { splashGone }.first { it }
        delay(REST_AFTER_MS)
        updates.check(launcher, inSetup = state.value?.challenge == null)
    }

    private var updateShown = false

    /** Asks once while the app is open, and never on top of something else. */
    private fun updateReady() {
        if (updateShown || !free) return
        updateShown = true
        panel = Panel.UpdateReady
    }

    override fun onCleared() {
        updates.close()
        ads.close()
    }

    /** True once for each page, on the first visit. */
    fun firstLookAt(page: Screen): Boolean = !notes.helpSeen(page.name).also { if (!it) notes.helpShown(page.name) }

    // Navigation

    fun openTab(target: Screen) {
        pickGoal = false
        if (target != screen) moments.add(Moment.PAGE_OPENED)
        stack = if (target == Screen.TODAY) listOf(Screen.TODAY) else listOf(Screen.TODAY, target)
        if (target == Screen.CALENDAR) {
            val c = state.value?.challenge ?: return
            val shown = c.dateAt(c.indexOf(today).coerceIn(0, c.length - 1))
            monthOffset = (shown.year - c.start.year) * 12 + shown.monthValue - c.start.monthValue
        }
    }

    fun open(target: Screen) { stack = stack + target }
    fun back() {
        if (pickGoal && screen == Screen.GOAL) pickGoal = false
        else if (canGoBack) stack = stack.dropLast(1)
    }

    // Work that writes data. A second tap waits until the first one is stored.

    private var job: Job? = null

    private fun write(work: suspend (UiState) -> Unit) {
        val now = state.value ?: return
        if (job?.isActive == true) return
        job = viewModelScope.launch { work(now) }
    }

    fun say(@StringRes text: Int, vararg args: Any) { messageChannel.trySend(Message(text, *args)) }

    /** Called whenever the app comes to the front and when the date changes while it is open, so a new day shows up at once. */
    fun refreshDate() {
        val before = today
        today = LocalDate.now()
        // A new challenge never starts in the past.
        if (today != before && draft.start < today) draft = newDraft()
        val s = state.value ?: return
        val c = s.challenge ?: return
        viewModelScope.launch { getApplication<SaverApp>().reportLostStreak(c) }
        if (!free) return
        val index = c.indexOf(today)
        if (Stats(c, index).needsLighterPlan && index - s.settings.helpShownOn >= 14) {
            panel = Panel.LighterPlan
            write { repository.updateSettings { it.copy(helpShownOn = index) } }
        }
    }

    // Setting up

    private fun newDraft(start: LocalDate = StartRules.default(LocalDate.now())) = Draft(start, thisYearOnly = start.dayOfYear == 1, seed = Random.nextLong())

    fun setDraftStart(date: LocalDate) {
        if (!StartRules.allowed(date, today)) return
        val keep = draft.thisYearOnly && draft.start.dayOfYear != 1 && StartRules.canEndWithYear(date)
        draft = Draft(date, thisYearOnly = date.dayOfYear == 1 || keep, seed = draft.seed)
    }

    fun setDraftLength(thisYearOnly: Boolean) { draft = draft.copy(thisYearOnly = thisYearOnly) }

    fun prepareNewChallenge() {
        draft = newDraft()
        choice = PlanChoice()
        open(Screen.PLAN)
    }

    fun requestStart() {
        if (state.value?.challenge != null) panel = Panel.ReplaceChallenge else start()
    }

    fun start() = write { s ->
        val maxUnits = choice.maxUnits(s.money) ?: return@write
        panel = null
        repository.updateSettings { it.copy(countryCode = s.country.code) }
        val order = draft.order
        val restarted = s.challenge != null
        repository.startNew(draft.start, order, maxUnits)
        if (restarted) growth.send(Event.challengeRestarted)
        growth.send(Event.setupComplete(if (choice.standard == null) PlanName.CUSTOM else PlanName.of(maxUnits), if (draft.start == today) StartName.TODAY else StartName.FUTURE))
        // Wait until the new challenge is on screen, so the first page does not flash.
        state.first { shown -> shown?.challenge?.days?.map { it.number } == order }
        draft = newDraft()
        ads.openAfterSetup()
        openTab(Screen.TODAY)
    }

    /** Only while the challenge has not begun, so that no saving can get lost. */
    fun canStartToday(c: Challenge): Boolean = c.indexOf(today) < 0 && c.days.none { it.opened || it.saved }

    /** Starts the waiting challenge now, with the same plan. Extras that were already added stay. */
    fun startToday() = write { s ->
        val c = s.challenge ?: return@write
        if (canStartToday(c)) repository.startEarlier(today, newDraft(today).order, c.planAt(0))
    }

    fun setLanguage(tag: String) { getApplication<SaverApp>().pickedLanguage = tag }

    fun setCountry(country: Country) = write { s ->
        choice = choice.moved(s.money, Money(country))
        repository.setCountry(s.country, country)
        if (country.code != "IN" && s.settings.place == Place.UPI) repository.updateSettings { it.copy(place = Place.BANK) }
        back()
    }

    fun openChangePlan() {
        val s = state.value ?: return
        val c = s.challenge ?: return
        val i = c.indexOf(today)
        choice = PlanChoice.of(c.nextPlan(i), c.ownPlan(i, s.settings.ownPlan), s.money)
        open(Screen.CHANGE_PLAN)
    }

    fun changePlan(maxUnits: Int?) = write { s ->
        val c = s.challenge ?: return@write
        val value = maxUnits ?: return@write
        panel = null
        val own = choice.customUnits(s.money).takeIf { screen == Screen.CHANGE_PLAN } ?: c.ownPlan(c.indexOf(today), s.settings.ownPlan) ?: 0
        repository.changePlan((c.lastFixed(c.indexOf(today)) + 1).coerceAtLeast(0), value)
        repository.updateSettings { it.copy(ownPlan = own) }
        if (screen == Screen.CHANGE_PLAN) back()
        say(R.string.plan_applied, s.money.units(value.toLong()))
    }

    fun useLighterPlan() = changePlan(LIGHT_MAX)

    // Every day

    fun openToday() = editDay(today) { c, i ->
        moments.add(Moment.DAY_OPENED)
        repository.setDay(i, c.days[i].copy(opened = true))
        growth.send(Event.dayOpened)
    }

    private fun editDay(date: LocalDate, work: suspend (Challenge, Int) -> Unit) = write { s ->
        val c = s.challenge ?: return@write
        val i = c.indexOf(date)
        if (i in 0 until c.length) work(c, i)
    }

    fun setPlace(place: Place) = write { repository.updateSettings { it.copy(place = place) } }

    /** [typed] is what was really saved, or null for the amount of the card. The cards of the other days never change. */
    fun saveDay(index: Int, typed: Long? = null) = write { s ->
        val c = s.challenge ?: return@write
        if (index !in 0 until c.length || index > c.indexOf(today)) return@write
        if (c.days[index].saved) { panel = null; return@write } // From the reminder in the meantime.
        val card = c.cardAt(index)
        val own = typed?.takeIf { it != card && it >= c.unitMinor }
        val day = c.days[index].copy(opened = true, place = s.settings.place, ownMinor = own)
        val isToday = index == c.indexOf(today)
        // On the Today page the card itself shows what was saved.
        val onCard = isToday && screen == Screen.TODAY && (panel == null || panel is Panel.ChangeAmount)
        panel = null
        if (onCard) moments.add(Moment.DAY_SAVED)
        repository.setDay(index, day)
        if (isToday) Reminder.hide(getApplication())
        val after = c.copy(days = c.days.toMutableList().also { it[index] = day })
        getApplication<SaverApp>().reportSaved(after, index)
        if (own != null) growth.send(Event.ownAmount(if (own < card) OwnAmount.LESS else OwnAmount.MORE))
        val streak = Stats(after, after.indexOf(today)).streak
        val enough = growth.values.app.reviewMinStreak
        if (streak >= enough && Stats(c, c.indexOf(today)).streak < enough) reviewLater()
        if (onCard) {
            buzz(Buzz.SAVED, s.settings)
            celebrateLater(index, c)
        } else {
            say(R.string.amount_saved, s.money.text(after.amountAt(index)))
            celebrate(s, after)
        }
    }

    fun removeDay(index: Int) = write { s ->
        val c = s.challenge ?: return@write
        val place = c.days[index].place ?: return@write
        panel = null
        if ((c.balances()[place] ?: 0L) < c.amountAt(index)) {
            say(R.string.remove_withdrawal_first)
        } else {
            repository.setDay(index, c.days[index].copy(place = null, ownMinor = null))
            growth.send(Event.dayUndone)
            say(R.string.entry_removed)
        }
    }

    /** Returns false when the amount is not valid. */
    fun addEntry(typed: String, withdraw: Boolean): Boolean {
        val s = state.value ?: return false
        val c = s.challenge ?: return false
        val amount = s.money.parse(typed) ?: return false
        val place = s.settings.place
        if (withdraw && amount > (c.balances()[place] ?: 0L)) return false
        val index = c.indexOf(today).coerceIn(0, c.length - 1)
        val signed = if (withdraw) -amount else amount
        write {
            panel = null
            repository.addEntry(index, signed, place)
            say(R.string.plain_text, (if (withdraw) "" else "+") + s.money.text(signed))
            if (!withdraw) celebrate(s, c.copy(entries = c.entries + Entry(0, index, signed, place)), onlyGoal = true)
        }
        return true
    }

    fun removeEntry(entry: Entry) = write { s ->
        val c = s.challenge ?: return@write
        panel = null
        if (entry.amountMinor > 0 && (c.balances()[entry.place] ?: 0L) < entry.amountMinor) {
            say(R.string.remove_withdrawal_first)
        } else {
            repository.deleteEntry(entry.id)
        }
    }

    /** After some days without a gap, a week by default: when the total has finished and everything on top of the page was closed. */
    private fun reviewLater() {
        viewModelScope.launch {
            delay(CELEBRATE_AFTER_MS + 500)
            snapshotFlow { free }.first { it }
            delay(500)
            if (free) reviewChannel.trySend(Unit)
        }
    }

    private var later: Job? = null

    /** Lets the total finish first. Nothing comes when the saving was taken back in the meantime. */
    private fun celebrateLater(index: Int, saved: Challenge) {
        later?.cancel()
        later = viewModelScope.launch {
            delay(CELEBRATE_AFTER_MS)
            snapshotFlow { free }.first { it }
            val now = state.value ?: return@launch
            val c = now.challenge ?: return@launch
            if (c.start == saved.start && c.days.getOrNull(index)?.saved == true) celebrate(now, c, buzzed = true)
        }
    }

    /** Shows a milestone, the finished goal or, after the very first save, the reminder question. Also vibrates. */
    private suspend fun celebrate(s: UiState, c: Challenge, onlyGoal: Boolean = false, buzzed: Boolean = false) {
        val stats = Stats(c, c.indexOf(today))
        val days = stats.savedIndices.size
        val done = s.settings.celebrated
        val dayKey = "days$days"
        val goalKey = s.settings.goalKey
        val milestone = !onlyGoal && (days == 30 || days == 100 || days == c.length) && dayKey !in done
        val goalReached = s.settings.goalMinor in 1..stats.saved && goalKey !in done
        if (milestone || goalReached) moments.add(Moment.CELEBRATED)
        if (milestone || goalReached) buzz(Buzz.CELEBRATION, s.settings) else if (!buzzed) buzz(Buzz.SAVED, s.settings)
        when {
            milestone -> {
                panel = Panel.DaysReached(days)
                repository.updateSettings { it.copy(celebrated = it.celebrated + dayKey) }
            }
            goalReached -> {
                panel = Panel.GoalReached
                repository.updateSettings { it.copy(celebrated = it.celebrated + goalKey) }
            }
            // On the last day there is nothing left to be reminded of.
            !onlyGoal && !s.settings.reminderAsked && stats.today < c.length - 1 -> {
                panel = Panel.ReminderTime
                repository.updateSettings { it.copy(reminderAsked = true) }
            }
        }
    }

    // Goal and settings

    fun saveGoal(kind: GoalKind, name: String, typed: String) = write { s ->
        val amount = s.money.parse(typed) ?: return@write
        repository.updateSettings { it.copy(goalKind = kind, goalName = name.trim(), goalMinor = amount) }
        if (s.settings.goalMinor <= 0 || pickGoal) growth.send(Event.goalCreated(GoalName.of(kind)))
        pickGoal = false
        panel = null
    }

    /** Only the goal goes. The savings, the streak and the calendar stay as they are. */
    fun removeGoal() = write {
        repository.updateSettings { it.withoutGoal() }
        pickGoal = false
        panel = null
    }

    /** A theme that was just picked. It shows at once, also while it is still being stored. */
    var pickedTheme by mutableStateOf<ThemeMode?>(null)

    fun setTheme(theme: ThemeMode) = write {
        pickedTheme = theme
        panel = null
        repository.updateSettings { it.copy(theme = theme) }
    }

    /** Switching it on vibrates once, as a sample. */
    fun setVibration(on: Boolean) = write { s ->
        repository.updateSettings { it.copy(vibration = on) }
        buzz(Buzz.SAVED, s.settings.copy(vibration = on))
    }

    fun setShareUsage(on: Boolean) = write { repository.updateSettings { it.copy(shareUsage = on) } }

    fun setShareAmount(show: Boolean) = write { repository.updateSettings { it.copy(shareAmount = show) } }
    fun setShareColor(color: CardColor) = write { repository.updateSettings { it.copy(shareColor = color) } }

    fun setReminder(minuteOfDay: Int, timeText: String) = write { s ->
        panel = null
        repository.updateSettings { it.copy(reminderOn = true, reminderMinute = minuteOfDay, reminderAsked = true) }
        Reminder.schedule(getApplication(), minuteOfDay)
        if (!s.settings.reminderOn) growth.send(Event.reminderSet(OnOffName.ON))
        if (Reminder.canNotify(getApplication())) say(R.string.reminder_set, timeText) else say(R.string.notifications_denied)
    }

    /** Whenever the app comes to the front, after the first page is shown. The alarm may be gone although the reminder is on. */
    suspend fun keepReminder() {
        snapshotFlow { splashGone }.first { it }
        delay(REST_AFTER_MS)
        withContext(Dispatchers.IO) {
            val settings = repository.settings.first()
            if (settings.reminderOn) Reminder.restore(getApplication(), settings.reminderMinute)
        }
    }

    fun reminderDenied() {
        panel = null
        say(R.string.notifications_denied)
    }

    fun stopReminder() = write { s ->
        panel = null
        repository.updateSettings { it.copy(reminderOn = false) }
        Reminder.cancel(getApplication())
        if (s.settings.reminderOn) growth.send(Event.reminderSet(OnOffName.OFF))
    }

    /** Shows the real notification now, so the user can see how it looks. */
    fun testReminder() {
        val s = state.value ?: return
        val c = s.challenge ?: return
        if (c.indexOf(today) in 0 until c.length) Reminder.showToday(getApplication(), c, s.money)
        else {
            panel = null // The message would be hidden behind it.
            say(R.string.challenge_not_running)
        }
    }

    fun deleteAll() = write {
        panel = null
        Reminder.cancel(getApplication())
        repository.deleteAll()
        draft = newDraft()
        choice = PlanChoice()
        stack = listOf(Screen.TODAY)
    }

    fun export(uri: Uri) = write { s ->
        val c = s.challenge ?: return@write
        if (writeFile(uri, Csv.of(c, s.money))) growth.send(Event.backupMade(FileKind.SHEET))
    }

    private suspend fun writeFile(uri: Uri, text: String): Boolean {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val stream = checkNotNull(getApplication<Application>().contentResolver.openOutputStream(uri, "wt"))
                stream.use { it.write(text.toByteArray()) }
            }.isSuccess
        }
        say(if (ok) R.string.exported else R.string.export_failed)
        return ok
    }

    fun saveBackup(uri: Uri) = write {
        val backup = repository.backup() ?: return@write
        if (writeFile(uri, BackupFile.write(backup))) growth.send(Event.backupMade(FileKind.FILE))
    }

    /** Checks the whole file first. Nothing is changed until the user confirms in the dialog. */
    fun openBackup(uri: Uri) = write {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val stream = checkNotNull(getApplication<Application>().contentResolver.openInputStream(uri))
                BackupFile.read(stream.use(::readLimited))
            }
        }
        result.onSuccess { panel = Panel.RestoreBackup(it) }
            .onFailure { say(if (it is NewerBackupException) R.string.restore_newer else R.string.restore_bad_file) }
    }

    /** Stops early, so that a video picked by mistake does not fill the memory. */
    private fun readLimited(stream: InputStream): String {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(16_384)
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) return bytes.toString("UTF-8")
            bytes.write(buffer, 0, count)
            if (bytes.size() > BackupFile.MAX_BYTES) throw BadBackupException("File is too big")
        }
    }

    fun restore(backup: Backup) = write {
        panel = null
        // On a phone without the permission the reminder could not ring, so it is asked again after the next save.
        val rings = backup.settings.reminderOn && Reminder.hasPermission(getApplication())
        val settings = if (backup.settings.reminderOn && !rings) backup.settings.copy(reminderOn = false, reminderAsked = false) else backup.settings
        try {
            repository.restore(backup.copy(settings = settings))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            say(R.string.restore_failed)
            return@write
        }
        Reminder.cancel(getApplication())
        if (rings) Reminder.schedule(getApplication(), settings.reminderMinute)
        growth.send(Event.backupRestored(FileKind.FILE))
        openTab(Screen.TODAY)
        say(R.string.restored)
    }

    /** The share sheet came up. */
    fun shared() { growth.send(Event.shareSent(if (state.value?.settings?.shareAmount == true) ShareMode.AMOUNT else ShareMode.PERCENT)) }

    companion object {
        fun allCountries(phone: String): List<Country> = Countries.all.sortedByDescending { it.code == phone }
    }
}
