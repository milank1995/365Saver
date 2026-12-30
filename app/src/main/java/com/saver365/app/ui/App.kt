package com.saver365.app.ui

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saver365.app.R
import com.saver365.app.data.ThemeMode
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Stats
import kotlinx.coroutines.launch

private class Tab(val screen: Screen, val label: Int, val icon: Int, val selectedIcon: Int)

private val Tabs = listOf(
    Tab(Screen.TODAY, R.string.today, R.drawable.ic_today, R.drawable.ic_today_fill),
    Tab(Screen.CALENDAR, R.string.calendar, R.drawable.ic_calendar, R.drawable.ic_calendar_fill),
    Tab(Screen.PROGRESS, R.string.progress, R.drawable.ic_chart, R.drawable.ic_chart_fill),
    Tab(Screen.GOAL, R.string.goal, R.drawable.ic_flag, R.drawable.ic_flag_fill),
)

@Composable
fun App(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val current = state
    SaverTheme(current?.settings?.theme ?: ThemeMode.SYSTEM) {
        CompositionLocalProvider(LocalMotion provides motionAllowed()) {
            Box(Modifier.fillMaxSize().background(colors.background)) {
                if (current != null) Content(vm, current)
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
    val isTab = Tabs.any { it.screen == screen }

    LaunchedEffect(Unit) {
        vm.messages.collect { message ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(texts.getString(message.text, *message.args))
        }
    }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(haptics) { vm.buzzes.collect { haptics.play(it) } }
    LaunchedEffect(challenge != null) { vm.refreshDate() }
    BackHandler(enabled = vm.canGoBack) { vm.back() }

    val scope = rememberCoroutineScope()
    val cardLayer = rememberGraphicsLayer()
    var sharing by remember { mutableStateOf(false) }
    val goalForm = remember(screen == Screen.EDIT_GOAL, state.country.code) {
        GoalForm(state.settings, if (state.settings.goalMinor > 0) state.money.input(state.settings.goalMinor) else "")
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (isTab && !setup) {
                Column {
                    HorizontalDivider(color = colors.outlineVariant)
                    NavigationBar(containerColor = colors.background) {
                        Tabs.forEach { tab ->
                            val on = tab.screen == screen
                            NavigationBarItem(
                                selected = on, onClick = { vm.openTab(tab.screen) },
                                icon = { Icon(painterResource(if (on) tab.selectedIcon else tab.icon), contentDescription = null) },
                                label = { FitText(stringResource(tab.label), 12, LocalContentColor.current, FontWeight.Medium, maxScale = 1.2f) },
                            )
                        }
                    }
                }
            } else {
                val maxUnits = vm.choice.maxUnits(state.money)
                when (screen) {
                    Screen.LANGUAGE -> Footer(stringResource(if (setup) R.string.next else R.string.save)) { if (setup) vm.open(Screen.PLAN) else vm.back() }
                    Screen.START -> Footer(stringResource(R.string.save)) { vm.back() }
                    Screen.PLAN -> Footer(stringResource(R.string.start_challenge), maxUnits != null) { vm.requestStart() }
                    Screen.CHANGE_PLAN -> Footer(stringResource(R.string.apply_tomorrow), maxUnits != null) { vm.changePlan(maxUnits) }
                    Screen.EDIT_GOAL -> Footer(stringResource(R.string.save), state.money.parse(goalForm.amount) != null) {
                        vm.saveGoal(goalForm.kind, goalForm.name, goalForm.amount)
                    }
                    Screen.SHARE -> Footer(stringResource(R.string.share), !sharing) {
                        sharing = true
                        scope.launch {
                            try {
                                if (!shareCard(context, cardLayer)) vm.say(R.string.share_failed)
                            } finally {
                                sharing = false
                            }
                        }
                    }
                    else -> Unit
                }
            }
        },
    ) { padding ->
        // The footer moves above the keyboard by itself; the country list has no footer.
        val keyboard = if (screen == Screen.COUNTRY) Modifier.imePadding() else Modifier
        Column(Modifier.fillMaxSize().padding(padding).then(keyboard), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                Header(vm, state, stats, screen, setup)
                // A new scroll position for every screen.
                key(screen) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp)) {
                        when (screen) {
                            Screen.LANGUAGE -> LanguageScreen(state, setup, vm::setLanguage) { vm.open(Screen.COUNTRY) }
                            Screen.COUNTRY -> CountryScreen(state, phoneCountry, vm::setCountry)
                            Screen.START -> StartDateScreen(vm)
                            Screen.PLAN -> PlanScreen(vm, state, changing = false)
                            Screen.CHANGE_PLAN -> PlanScreen(vm, state, changing = true)
                            Screen.EDIT_GOAL -> EditGoalScreen(goalForm, state)
                            Screen.TODAY -> if (stats != null) TodayScreen(vm, state, stats)
                            Screen.CALENDAR -> if (stats != null) CalendarScreen(vm, state, stats)
                            Screen.PROGRESS -> if (stats != null) ProgressScreen(vm, state, stats)
                            Screen.GOAL -> if (stats != null) GoalScreen(vm, state, stats)
                            Screen.SHARE -> if (stats != null) ShareScreen(vm, state, stats, cardLayer)
                            Screen.SETTINGS -> if (stats != null) SettingsScreen(vm, state, stats)
                        }
                    }
                }
            }
        }
    }
    PanelHost(vm, state, stats)
}

@Composable
private fun Footer(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(colors.background), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalDivider(color = colors.outlineVariant)
        PrimaryButton(text, Modifier.widthIn(max = 560.dp).navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp), enabled, onClick)
    }
}

@Composable
private fun Header(vm: AppViewModel, state: UiState, stats: Stats?, screen: Screen, setup: Boolean) {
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
        Screen.EDIT_GOAL -> R.string.choose_goal
        Screen.SHARE -> R.string.share_progress
    }
    val isTab = Tabs.any { it.screen == screen }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
        if (setup && (screen == Screen.LANGUAGE || screen == Screen.PLAN)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) { step ->
                    val on = step == 0 || screen == Screen.PLAN
                    Box(Modifier.weight(1f).height(5.dp).background(if (on) colors.primary else colors.outlineVariant, CircleShape))
                }
            }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isTab && vm.canGoBack) RoundIcon(R.drawable.ic_back, stringResource(R.string.back)) { vm.back() }
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
                if (isTab) Muted(vm.today.long(appLocale()))
                // The same height in every language, so the list below does not jump.
                if (screen == Screen.LANGUAGE) Muted(if (currentLanguage() == "en") "भाषा चुनें" else "Choose your language")
            }
            if (isTab && stats != null) {
                Tag(stats.streak.toString(), R.drawable.ic_fire, Accent.ORANGE)
                RoundIcon(R.drawable.ic_settings, stringResource(R.string.settings)) { vm.open(Screen.SETTINGS) }
            }
        }
        if (screen == Screen.PLAN) {
            val units = Engine.amount(26, vm.choice.maxUnits(state.money) ?: 365)
            Muted(stringResource(R.string.how_it_works, state.money.units(units)))
        }
        if (screen == Screen.CHANGE_PLAN) Muted(stringResource(R.string.past_stays))
    }
}
