package com.saver365.app.ui

import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saver365.app.R
import com.saver365.app.ads.DebugTools
import com.saver365.app.ads.bannerOpen
import com.saver365.app.growth.Event
import com.saver365.app.growth.LanguageName
import com.saver365.app.growth.PlanName
import com.saver365.app.growth.Tap
import com.saver365.app.growth.ThemeName
import com.saver365.app.growth.UserProperty
import com.saver365.app.logic.Stats
import com.saver365.app.widget.TodayWidget
import kotlinx.coroutines.launch

private val Tabs = listOf(
    Tab(Tap.TAB_TODAY, Screen.TODAY, R.string.today, R.drawable.ic_home, R.drawable.ic_home_fill),
    Tab(Tap.TAB_CALENDAR, Screen.CALENDAR, R.string.calendar, R.drawable.ic_calendar, R.drawable.ic_calendar_fill),
    Tab(Tap.TAB_PROGRESS, Screen.PROGRESS, R.string.progress, R.drawable.ic_chart, R.drawable.ic_chart_fill),
    Tab(Tap.TAB_GOAL, Screen.GOAL, R.string.goal, R.drawable.ic_flag, R.drawable.ic_flag_fill),
)

@Composable
fun App(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val current = state
    val stored = current?.settings?.theme
    if (stored != null) {
        TellAndroid(stored)
        LaunchedEffect(stored) { vm.rememberTheme(stored) }
    }
    LaunchedEffect(stored, vm.pickedTheme) { if (stored == vm.pickedTheme) vm.pickedTheme = null }
    // Without ads the phone keeps its line. Decided together with the first frame of the page; later it only changes when nothing can move under the finger.
    val line = hasGestureLine()
    val hide = vm.ads.hasBanners && line
    var lineHidden by remember(vm.pageReady, line) { mutableStateOf(hide) }
    LaunchedEffect(hide, vm.screen, vm.panel == null) { if (!hide || vm.screen != Screen.TODAY && vm.panel == null) lineHidden = hide }
    CompositionLocalProvider(LocalLineHidden provides lineHidden) {
        SaverTheme(vm.pickedTheme ?: stored ?: vm.firstTheme, covered = vm.panel != null) {
            CompositionLocalProvider(LocalMotion provides motionAllowed()) {
                if (current != null && vm.pageReady) Content(vm, current)
                // The page is drawn below the first picture before that goes away.
                if (!vm.splashGone) SplashPage(vm)
                if (vm.blocked && vm.opened) OfflineCover(vm)
                DebugTools.Menu()
            }
        }
    }
}

@Composable
private fun Content(vm: AppViewModel, state: UiState) {
    val context = LocalContext.current
    val phoneCountry = remember { Resources.getSystem().configuration.locales[0].country }
    val texts by rememberUpdatedState(LocalTexts.current)
    val snackbar = remember { SnackbarHostState() }
    val challenge = state.challenge
    val stats = remember(challenge, vm.today) { challenge?.let { Stats(it, it.indexOf(vm.today)) } }

    // Before the first challenge there are only two pages: language and plan.
    val screen = if (stats == null && vm.screen !in setOf(Screen.PLAN, Screen.START, Screen.COUNTRY)) Screen.LANGUAGE else vm.screen
    val setup = stats == null
    val isTab = Tabs.any { it.screen == screen } && !setup

    LaunchedEffect(Unit) {
        vm.messages.collect { message ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(texts.getString(message.text, *message.args))
        }
    }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(haptics) { vm.buzzes.collect { haptics.play(it) } }
    LaunchedEffect(challenge != null) { vm.refreshDate() }
    LaunchedEffect(context) { vm.reviews.collect { context.findActivity()?.let(vm.review::ask) } }
    BackHandler(enabled = vm.canGoBack) { vm.back() }

    val announceIn = currentLanguage()
    LaunchedEffect(Unit) { vm.announce(announceIn) }

    val banners = rememberBanners(vm)
    val place = if (setup) null else bannerPlace(vm, screen)
    val banner = place?.let { banners[it.unitId] }
    // What an ad would take of this page.
    val adHeight = if (banner != null) slotHeight(banner) else 0.dp
    // On Today and below an open panel nothing may move under the finger. There an ad only comes with the next page.
    val busy = screen == Screen.TODAY || vm.panel != null
    val adWanted = banner != null && banner.needsSpace(place.hideWhenEmpty)
    var adOpen by remember(screen) { mutableStateOf(adWanted) }
    LaunchedEffect(screen, adWanted, busy) { adOpen = bannerOpen(adOpen, adWanted, busy) }
    FollowInternet(vm, screen, busy)
    // What the ad takes now; nothing while there is none.
    val slot = if (adOpen && adWanted) adHeight else 0.dp
    // Today and Calendar never scroll. They find out while they are measured if they have room for an ad. The menu and the slot are placed after that, in the same frame.
    val fixed = screen == Screen.TODAY || screen == Screen.CALENDAR
    val adFits = remember(screen) { mutableStateOf(!fixed) }
    val font = LocalDensity.current.fontScale
    val slotShown = { slot > 0.dp && adFits.value }
    // Loaded as soon as the page could show it, also while it has no space yet.
    LaunchedEffect(banner, screen) { if (banner != null) snapshotFlow { adFits.value }.collect { if (it) banner.wanted = true } }
    val aboveSlot = Modifier.offset { IntOffset(0, if (slotShown()) -slot.roundToPx() else 0) }

    val scope = rememberCoroutineScope()
    val cardLayer = rememberGraphicsLayer()
    var sharing by remember { mutableStateOf(false) }

    val page = pageName(vm.panel, screen, setup)
    // Again when the app comes back to the front.
    LifecycleStartEffect(page) {
        vm.growth.send(Event.screenView(page))
        onStopOrDispose { }
    }
    val pageNow by rememberUpdatedState(page)
    val taps: (Tap) -> Unit = remember(vm) { { button -> vm.growth.send(Event.buttonTap(button, pageNow)) } }
    val language = when (currentLanguage()) { "hi" -> LanguageName.HINDI; "hi-Latn" -> LanguageName.HINGLISH; else -> LanguageName.ENGLISH }
    LaunchedEffect(language) { vm.growth.describe(UserProperty.LANGUAGE, language) }
    val theme = ThemeName.of(state.settings.theme)
    LaunchedEffect(theme) { vm.growth.describe(UserProperty.THEME, theme) }
    val plan = stats?.let { PlanName.of(it.challenge.planAt(it.today.coerceIn(0, it.challenge.length - 1))) }
    LaunchedEffect(plan) { if (plan != null) vm.growth.describe(UserProperty.PLAN, plan) }

    CompositionLocalProvider(LocalTaps provides taps) {
        // A screen reader must not find the page behind a celebration.
        Box(Modifier.fillMaxSize().then(if (isCelebration(vm.panel)) Modifier.clearAndSetSemantics {} else Modifier)) {
            PageWithGlow(pageAccent(vm, state, stats, screen)) {
                PageBackground(Modifier.matchParentSize())
                Column(
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val height = pageHeight()
                    Column(Modifier.widthIn(max = 560.dp).weight(1f)) {
                        Header(vm, state, stats, screen, setup, compact = height <= 700.dp)
                        // A new scroll position for every screen.
                        key(screen) {
                            if (setup && screen == Screen.LANGUAGE) FirstPage(vm, state, phoneCountry)
                            else if (fixed && stats != null) {
                                Box(
                                    Modifier.fillMaxSize().bottomBarPadding().padding(bottom = MENU_HEIGHT + MENU_GAP).layout { measurable, constraints ->
                                        val space = constraints.maxHeight.toDp()
                                        adFits.value = if (screen == Screen.TODAY) todayHasRoom(stats, height, font, space, adHeight) else calendarHasRoom(font, space, adHeight)
                                        val content = measurable.measure(constraints)
                                        layout(content.width, content.height) { content.place(0, 0) }
                                    },
                                ) { if (screen == Screen.TODAY) TodayScreen(vm, state, stats, height, slot) else CalendarScreen(vm, state, stats, slot) }
                            } else {
                                // Tabs scroll away below the menu; on the other pages the footer or the button bar comes next.
                                val end = if (hasFooter(screen)) Modifier else Modifier.bottomBarPadding().padding(bottom = if (isTab) MENU_HEIGHT + MENU_GAP else 0.dp)
                                // The footer moves above the keyboard by itself; the country list has no footer.
                                val keyboard = if (screen == Screen.COUNTRY) Modifier.imePadding() else Modifier
                                val scroll = rememberScrollState()
                                Column(
                                    Modifier.fillMaxSize().then(if (slot > 0.dp) Modifier.bottomBarPadding().padding(bottom = slot) else Modifier).then(keyboard).then(if (hasFooter(screen)) Modifier.fadeAbove(scroll, colors.background) else Modifier).verticalScroll(scroll)
                                        .then(end).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                                ) {
                                    when (screen) {
                                        Screen.LANGUAGE -> LanguageTiles(phoneCountry, vm::setLanguage)
                                        Screen.COUNTRY -> CountryScreen(state, phoneCountry, vm::setCountry)
                                        Screen.START -> StartDateScreen(vm)
                                        Screen.PLAN -> PlanScreen(vm, state, changing = false)
                                        Screen.CHANGE_PLAN -> PlanScreen(vm, state, changing = true)
                                        Screen.TODAY, Screen.CALENDAR -> Unit
                                        Screen.PROGRESS -> if (stats != null) ProgressScreen(vm, state, stats)
                                        Screen.GOAL -> if (stats != null) GoalScreen(vm, state, stats)
                                        Screen.SHARE -> if (stats != null) ShareScreen(vm, state, stats, cardLayer)
                                        Screen.WIDGET -> WidgetScreen(vm, state)
                                        Screen.SETTINGS -> if (stats != null) SettingsScreen(vm, state, stats)
                                    }
                                }
                            }
                        }
                    }
                    val maxUnits = vm.choice.maxUnits(state.money)
                    when (screen) {
                        Screen.LANGUAGE -> Footer(if (setup) Tap.CONTINUE else Tap.SAVE, stringResource(if (setup) R.string.start_challenge else R.string.save)) { if (setup) vm.open(Screen.PLAN) else vm.back() }
                        Screen.START -> Footer(Tap.SAVE, stringResource(R.string.save)) { vm.back() }
                        Screen.PLAN -> Footer(Tap.START_CHALLENGE, stringResource(R.string.start_challenge), maxUnits != null) { vm.requestStart() }
                        Screen.CHANGE_PLAN -> Footer(Tap.APPLY_PLAN, stringResource(R.string.apply_tomorrow), maxUnits != null && maxUnits != stats?.let { it.challenge.nextPlan(it.today) }) { vm.changePlan(maxUnits) }
                        Screen.SHARE -> Footer(Tap.SHARE_SEND, stringResource(R.string.share), !sharing, R.drawable.ic_share) {
                            sharing = true
                            scope.launch {
                                try {
                                    if (shareCard(context, cardLayer)) vm.shared() else vm.say(R.string.share_failed)
                                } finally {
                                    sharing = false
                                }
                            }
                        }
                        Screen.WIDGET -> Footer(Tap.WIDGET_ADD, stringResource(R.string.add_to_home), icon = R.drawable.ic_add) { if (!TodayWidget.requestPin(context)) vm.say(R.string.widget_manual) }
                        else -> Unit
                    }
                }
            }
            PageTheme {
                // What scrolls away at the bottom fades out below the menu and the button bar.
                if (!fixed && !hasFooter(screen)) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).then(aboveSlot).fillMaxWidth().background(Brush.verticalGradient(0f to colors.background.copy(alpha = 0f), .58f to colors.background))
                            .bottomBarPadding().height(if (isTab) 104.dp else 16.dp),
                    )
                }
                if (isTab) {
                    BottomMenu(
                        Tabs, screen, Modifier.align(Alignment.BottomCenter).then(aboveSlot).bottomBarPadding().padding(start = 16.dp, end = 16.dp, bottom = MENU_GAP).widthIn(max = 560.dp),
                        vm::openTab,
                    )
                }
                // A sheet stands on the ad. Then the page is dimmed here and not by the sheet, so that the ad stays as it is.
                val dim by animateFloatAsState(if (isSheet(vm.panel)) 1f else 0f, if (LocalMotion.current) tween(PAGE_MS) else snap(), label = "dim")
                if (slotShown()) Box(Modifier.matchParentSize().graphicsLayer { alpha = dim }.background(Scrim))
                banners.values.forEach { each ->
                    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                    BannerSlot(each, place?.shimmer != false, covered = keyboard || isCelebration(vm.panel), Modifier.align(Alignment.BottomCenter)) { each === banner && slotShown() }
                }
                // A message lies exactly over the menu, so it never covers half of a text. Where there is no menu the page ends behind it.
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).then(aboveSlot)) { data ->
                    val shape = RoundedCornerShape(if (isTab) 34.dp else 24.dp)
                    Box(
                        Modifier.fillMaxWidth().then(if (isTab) Modifier else Modifier.background(Brush.verticalGradient(0f to colors.background.copy(alpha = 0f), .2f to colors.background)))
                            .bottomBarPadding().imePadding().padding(start = 16.dp, end = 16.dp, top = if (isTab) 0.dp else 24.dp, bottom = MENU_GAP),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = MENU_HEIGHT).shadow(8.dp, shape).background(palette.message, shape).padding(horizontal = 20.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(data.visuals.message, color = palette.onMessage, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
                    }
                }
            }
        }
        // A panel is a window of its own and would lie over the first picture.
        if (vm.opened) PanelHost(vm, state, stats, aboveAd = if (slotShown()) slot else 0.dp)
    }
}

/** What goes on below the button at the bottom fades out there. */
private fun Modifier.fadeAbove(scroll: ScrollState, page: Color) = drawWithContent {
    drawContent()
    val fade = 28.dp.toPx()
    if (scroll.canScrollForward) drawRect(Brush.verticalGradient(listOf(page.copy(alpha = 0f), page), size.height - fade, size.height), Offset(0f, size.height - fade))
}

private fun hasFooter(screen: Screen) =
    screen in setOf(Screen.LANGUAGE, Screen.START, Screen.PLAN, Screen.CHANGE_PLAN, Screen.SHARE, Screen.WIDGET)

/** Every page has its own light: the month, the goal or the plan that it shows. */
private fun pageAccent(vm: AppViewModel, state: UiState, stats: Stats?, screen: Screen): Accent = when (screen) {
    Screen.TODAY -> if (stats != null) todayAccent(stats) else Accent.GREEN
    Screen.CALENDAR -> if (stats != null) accentOf(stats.challenge.start.withDayOfMonth(1).plusMonths(vm.monthOffset.toLong()).month) else Accent.GREEN
    Screen.GOAL -> accentOf(state.settings.goalKind)
    Screen.PLAN, Screen.CHANGE_PLAN -> accentOfPlan(vm.choice.standard)
    Screen.START -> accentOf(vm.draft.start.month)
    Screen.LANGUAGE -> Accent.GREEN
    else -> Accent.TEAL
}

/** The height of the screen above the button bar, with a status bar of normal height. */
@Composable
private fun pageHeight(): Dp {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize.height
    return with(density) { (window - bottomBar.getBottom(density) - WindowInsets.statusBars.getTop(density)).toDp() } + 28.dp
}

@Composable
private fun Footer(button: Tap, text: String, enabled: Boolean = true, @DrawableRes icon: Int? = null, onClick: () -> Unit) = PrimaryButton(
    button, text, Modifier.widthIn(max = 560.dp).bottomBarPadding().imePadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp), enabled, icon, onClick = onClick,
)

@Composable
private fun Header(vm: AppViewModel, state: UiState, stats: Stats?, screen: Screen, setup: Boolean, compact: Boolean) {
    val title = when (screen) {
        Screen.TODAY -> R.string.today
        Screen.CALENDAR -> R.string.calendar
        Screen.PROGRESS -> R.string.progress
        Screen.GOAL -> R.string.goal
        Screen.SETTINGS -> R.string.settings
        Screen.LANGUAGE -> R.string.choose_language
        Screen.COUNTRY -> R.string.choose_country
        Screen.START -> R.string.start_question
        Screen.PLAN -> R.string.choose_plan
        Screen.CHANGE_PLAN -> R.string.change_plan
        Screen.SHARE -> R.string.share_progress
        Screen.WIDGET -> R.string.widget
    }
    val isTab = Tabs.any { it.screen == screen }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp)) {
        if (setup && (screen == Screen.LANGUAGE || screen == Screen.PLAN)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) { step ->
                    val on = step == 0 || screen == Screen.PLAN
                    Box(Modifier.weight(1f).height(5.dp).background(if (on) colors.primary else colors.outlineVariant, CircleShape))
                }
            }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isTab && vm.canGoBack) RoundIcon(Tap.BACK, R.drawable.ic_back, stringResource(R.string.back)) { vm.back() }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (setup && screen == Screen.LANGUAGE) stringResource(R.string.app_name) else stringResource(title), Modifier.weight(1f, fill = false), fontSize = if (isTab) 24.sp else 20.sp, lineHeight = if (isTab) 30.sp else 26.sp, fontWeight = FontWeight.Bold)
                    if (isTab && stats != null) HelpIcon(vm, screen)
                }
                if (isTab) Muted(vm.today.long(appLocale()))
            }
            if (setup && screen == Screen.LANGUAGE) CountryButton(state) { vm.open(Screen.COUNTRY) }
            if (isTab && stats != null) {
                if (stats.streak > 0) Tag(stats.streak.toString(), R.drawable.ic_fire, Accent.ORANGE)
                RoundIcon(Tap.SETTINGS, R.drawable.ic_settings, stringResource(R.string.settings)) { vm.open(Screen.SETTINGS) }
            }
        }
    }
}

/** Explains the page. It never opens by itself; on the first visit it only beats twice. Compose makes its touch area 48 dp, also where it looks smaller. */
@Composable
private fun HelpIcon(vm: AppViewModel, page: Screen) = key(page, vm.splashGone) {
    val beat = rememberTwoBeats { vm.splashGone && vm.firstLookAt(page) }
    val color = colors.primary
    Box(
        Modifier.size(30.dp).drawBehind { drawCircle(color, size.minDimension / 2 * (1 + .35f * beat.value), alpha = .3f * beat.value) }
            .clip(CircleShape).tappable(Tap.HELP) { vm.panel = Panel.Help(page) },
        contentAlignment = Alignment.Center,
    ) { AppIcon(R.drawable.ic_help, size = 24, tint = color, label = stringResource(R.string.help_for_page)) }
}
