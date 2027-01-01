package com.saver365.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.CUSTOM_MAX
import com.saver365.app.logic.CUSTOM_MIN
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Stats
import kotlin.math.abs
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelHost(vm: AppViewModel, state: UiState, stats: Stats?) {
    val panel = vm.panel ?: return
    val close = { vm.panel = null }
    val light = panelAccent(panel, state, stats).color
    when (panel) {
        is Panel.DaysReached, is Panel.GoalReached -> CelebrationPage(vm, panel, state, stats)
        is Panel.RemoveDay, is Panel.RemoveEntry, is Panel.ReplaceChallenge, is Panel.DeleteAll, is Panel.RestoreBackup ->
            Dialog(onDismissRequest = close) {
                Surface(shape = RoundedCornerShape(28.dp), color = colors.surface) {
                    // Scrolls when a big font makes the text longer than the screen.
                    Column(Modifier.fillMaxWidth().panelGlow(light).verticalScroll(rememberScrollState()).padding(20.dp)) { CenterPanel(panel, vm, state, stats) }
                }
            }
        else -> {
            val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val scope = rememberCoroutineScope()
            // A long panel stays below the status bar and scrolls.
            val density = LocalDensity.current
            val bars = WindowInsets.statusBars.getTop(density) + WindowInsets.navigationBars.getBottom(density)
            val highest = with(density) { (LocalWindowInfo.current.containerSize.height - bars).toDp() } - 8.dp
            ModalBottomSheet(
                onDismissRequest = close, sheetState = sheet, containerColor = colors.surface, dragHandle = null,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), scrimColor = Scrim,
            ) {
                PlainNavigationBar()
                Box(Modifier.fillMaxWidth().heightIn(max = highest).panelGlow(light)) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                    ) {
                        Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp).size(36.dp, 4.dp).background(colors.onSurface.copy(alpha = .2f), CircleShape))
                        SheetPanel(panel, vm, state, stats)
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp).size(44.dp).clip(CircleShape)
                            .tappable(Tap.CLOSE) { scope.launch { sheet.hide() }.invokeOnCompletion { if (!sheet.isVisible) close() } },
                        contentAlignment = Alignment.Center,
                    ) { AppIcon(R.drawable.ic_close, size = 22, tint = colors.onSurfaceVariant, label = stringResource(R.string.close)) }
                }
            }
        }
    }
}

/** The light at the top of a panel says what it is about. */
private fun panelAccent(panel: Panel, state: UiState, stats: Stats?): Accent = when (panel) {
    is Panel.CustomPlan -> Accent.VIOLET
    is Panel.DayInfo -> stats?.challenge?.let { accentOf(Engine.dateOf(it.days[panel.index].number, it.length).month) } ?: Accent.GREEN
    is Panel.AddEntry -> if (panel.withdraw) Accent.ORANGE else Accent.GREEN
    is Panel.ReminderTime, is Panel.LighterPlan, is Panel.ReplaceChallenge, is Panel.DaysReached, is Panel.VideoOffer -> Accent.ORANGE
    is Panel.AutomaticBackup -> Accent.TEAL
    is Panel.RemoveDay, is Panel.RemoveEntry, is Panel.DeleteAll -> Accent.ROSE
    is Panel.EditGoal -> accentOf(panel.kind)
    is Panel.GoalReached -> accentOf(state.settings.goalKind)
    is Panel.RestoreBackup -> Accent.VIOLET
    is Panel.HowItWorks -> Accent.BLUE
    is Panel.ThemeChoice, is Panel.Privacy, is Panel.UpdateReady, is Panel.Announcement -> Accent.GREEN
}

/** A sheet is its own window. Its bars must follow the app's theme, not that of the phone. */
@Composable
private fun PlainNavigationBar() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    val light = palette.light
    SideEffect {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = false // The page behind it is dimmed.
        bars.isAppearanceLightNavigationBars = light
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
    }
}

@Composable
private fun SheetPanel(panel: Panel, vm: AppViewModel, state: UiState, stats: Stats?) {
    when (panel) {
        Panel.CustomPlan -> CustomPlanPanel(vm, state)
        is Panel.DayInfo -> if (stats != null) DayPanel(vm, state, stats, panel.index)
        is Panel.AddEntry -> if (stats != null) EntryPanel(vm, state, stats, panel.withdraw)
        is Panel.EditGoal -> if (stats != null) GoalPanel(panel, vm, state, stats)
        Panel.ReminderTime -> ReminderPanel(vm, state)
        Panel.ThemeChoice -> ThemePanel(vm, state)
        Panel.AutomaticBackup -> BackupPanel(vm)
        Panel.HowItWorks -> HowItWorksPanel(vm, state, stats)
        Panel.Privacy -> PrivacyPanel(vm)
        Panel.VideoOffer -> VideoPanel(vm)
        Panel.UpdateReady -> UpdatePanel(vm)
        is Panel.Announcement -> AnnouncementPanel(vm, panel)
        Panel.LighterPlan -> if (stats != null) LighterPlanPanel(vm, state, stats)
        else -> Unit
    }
}

/** The user's own daily maximum. It counts only after Save. */
@Composable
private fun CustomPlanPanel(vm: AppViewModel, state: UiState) {
    val money = state.money
    val changing = vm.screen == Screen.CHANGE_PLAN
    var typed by rememberSaveable { mutableStateOf(vm.choice.typed) }
    val units = PlanChoice(null, typed).customUnits(money)
    val title = stringResource(R.string.custom_title)
    PanelHead(R.drawable.ic_tune, Accent.VIOLET, title, small = true)
    AmountInput(state.country.symbol, typed, title) { typed = it }
    if (units == null) LiveLine(stringResource(R.string.amount_range, money.units(CUSTOM_MIN.toLong()), money.units(CUSTOM_MAX.toLong())))
    else {
        val total = money.text(planFigures(vm, state, units, changing).total)
        LiveLine(stringResource(R.string.until_date, planEnd(vm, state, changing).long(appLocale())) + ": " + total, total)
    }
    QuickAmounts(state, listOf(100L, 200L, 500L, 1000L).map { it * state.country.unitMinor }, typed) { typed = it }
    PrimaryButton(Tap.SAVE, stringResource(R.string.save), enabled = units != null) {
        vm.choice = PlanChoice(null, typed)
        vm.panel = null
    }
}

/** Asks before something is erased. */
@Composable
private fun CenterPanel(panel: Panel, vm: AppViewModel, state: UiState, stats: Stats?) {
    val money = state.money
    val days = (stats?.savedIndices?.size ?: 0).toString()
    when (panel) {
        is Panel.RemoveDay -> if (stats != null) {
            Confirm(
                vm, R.drawable.ic_delete_fill, Accent.ROSE, stringResource(R.string.remove_title),
                stringResource(R.string.remove_lowers_total, money.text(stats.challenge.amountAt(panel.index))), stringResource(R.string.remove),
            ) { vm.removeDay(panel.index) }
        }
        is Panel.RemoveEntry -> {
            val amount = panel.entry.amountMinor
            Confirm(
                vm, R.drawable.ic_delete_fill, Accent.ROSE, stringResource(R.string.remove_title),
                stringResource(if (amount > 0) R.string.remove_lowers_total else R.string.remove_raises_total, money.text(abs(amount))), stringResource(R.string.remove),
            ) { vm.removeEntry(panel.entry) }
        }
        is Panel.ReplaceChallenge -> Confirm(
            vm, R.drawable.ic_restart_fill, Accent.ORANGE, stringResource(R.string.replace_title),
            stringResource(R.string.replace_text, days), stringResource(R.string.start_challenge),
        ) { vm.start() }
        is Panel.DeleteAll -> Confirm(
            vm, R.drawable.ic_delete_fill, Accent.ROSE, stringResource(R.string.delete_title),
            stringResource(R.string.delete_text), stringResource(R.string.remove),
        ) { vm.deleteAll() }
        is Panel.RestoreBackup -> Confirm(
            vm, R.drawable.ic_restore, Accent.VIOLET, stringResource(R.string.restore_title),
            stringResource(R.string.restore_text, days, panel.backup.days.count { it.place != null }.toString()), stringResource(R.string.restore),
        ) { vm.restore(panel.backup) }
        else -> Unit
    }
}

@Composable
private fun Confirm(vm: AppViewModel, icon: Int, accent: Accent, title: String, text: String, yes: String, onYes: () -> Unit) {
    PanelHead(icon, accent, title, text)
    PrimaryButton(Tap.CONFIRM, yes, erases = true, onClick = onYes)
    SecondaryButton(Tap.CANCEL, stringResource(R.string.cancel), Modifier.padding(top = 4.dp)) { vm.panel = null }
}
