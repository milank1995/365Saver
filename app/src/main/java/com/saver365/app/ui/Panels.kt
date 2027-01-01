package com.saver365.app.ui

import com.saver365.app.logic.BASE_MAX
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.CUSTOM_MAX
import com.saver365.app.logic.CUSTOM_MIN
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Stats
import kotlin.math.abs
import kotlinx.coroutines.launch

private fun isCentred(panel: Panel) =
    panel is Panel.RemoveDay || panel is Panel.RemoveEntry || panel is Panel.ReplaceChallenge || panel is Panel.DeleteAll || panel is Panel.RestoreBackup

/** Slides up from the bottom. */
fun isSheet(panel: Panel?): Boolean = panel != null && !isCelebration(panel) && !isCentred(panel)

/** [aboveAd] is the height of the banner when there is one: a sheet stands on it and does not cover it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelHost(vm: AppViewModel, state: UiState, stats: Stats?, aboveAd: Dp) {
    val panel = vm.panel ?: return
    val close = { vm.panel = null }
    val light = panelAccent(panel, state, stats).color
    when {
        isCelebration(panel) -> CelebrationPage(vm, panel, state, stats)
        isCentred(panel) ->
            Dialog(onDismissRequest = close) {
                BarIcons(top = true, bottom = true)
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
            val bars = WindowInsets.statusBars.getTop(density) + bottomBar.getBottom(density)
            val window = LocalWindowInfo.current.containerSize.height
            val highest = with(density) { (window - bars).toDp() } - 8.dp - aboveAd
            val onAd = aboveAd > 0.dp
            val lift = if (onAd) with(density) { aboveAd.roundToPx() } + bottomBar.getBottom(density) else 0
            ModalBottomSheet(
                modifier = if (!onAd) Modifier else Modifier.padding(bottom = with(density) { lift.toDp() })
                    // While it slides it comes out from behind the ad.
                    .drawWithContent { clipRect(bottom = (window - lift).toFloat()) { this@drawWithContent.drawContent() } },
                contentWindowInsets = { if (onAd) WindowInsets(0) else BottomSheetDefaults.windowInsets },
                onDismissRequest = close, sheetState = sheet, containerColor = colors.surface, dragHandle = null,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), scrimColor = if (onAd) Color.Transparent else Scrim,
            ) {
                BarIcons(top = true, bottom = LocalDark.current) // The page above the sheet is dimmed.
                Box(Modifier.fillMaxWidth().heightIn(max = highest).panelGlow(light)) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                            .then(if (onAd) Modifier.windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets(bottom = lift))) else Modifier.imePadding().bottomBarPadding())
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
    is Panel.ChangeAmount -> Accent.GREEN
    is Panel.AddEntry -> if (panel.withdraw) Accent.ORANGE else Accent.GREEN
    is Panel.ReminderTime, is Panel.LighterPlan, is Panel.ReplaceChallenge, is Panel.DaysReached -> Accent.ORANGE
    is Panel.AutomaticBackup -> Accent.TEAL
    is Panel.RemoveDay, is Panel.RemoveEntry, is Panel.RemoveGoal, is Panel.DeleteAll -> Accent.ROSE
    is Panel.EditGoal -> accentOf(panel.kind)
    is Panel.GoalReached -> accentOf(state.settings.goalKind)
    is Panel.RestoreBackup -> Accent.VIOLET
    is Panel.Help -> Accent.GREEN
    is Panel.HowItWorks -> Accent.BLUE
    is Panel.ThemeChoice, is Panel.Privacy, is Panel.UpdateReady, is Panel.Announcement -> Accent.GREEN
}

@Composable
private fun ColumnScope.SheetPanel(panel: Panel, vm: AppViewModel, state: UiState, stats: Stats?) {
    when (panel) {
        Panel.CustomPlan -> CustomPlanPanel(vm, state)
        is Panel.DayInfo -> if (stats != null) DayPanel(vm, state, stats, panel.index)
        is Panel.AddEntry -> if (stats != null) EntryPanel(vm, state, stats, panel.withdraw)
        is Panel.EditGoal -> if (stats != null) GoalPanel(panel, vm, state, stats)
        Panel.RemoveGoal -> if (stats != null) RemoveGoalPanel(vm, state, stats)
        Panel.ReminderTime -> ReminderPanel(vm, state)
        Panel.ThemeChoice -> ThemePanel(vm, state)
        Panel.AutomaticBackup -> BackupPanel(vm)
        is Panel.Help -> HelpPanel(vm, state, panel.page)
        Panel.HowItWorks -> HowItWorksPanel(vm, state)
        Panel.Privacy -> PrivacyPanel(vm)
        is Panel.ChangeAmount -> if (stats != null) ChangeAmountPanel(vm, state, stats, panel.index)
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
    // On a short phone the button must still stand above the keyboard.
    if (isShort()) PanelTitle(title) else PanelHead(R.drawable.ic_tune, Accent.VIOLET, title, small = true)
    AmountInput(state.money, typed, title) { typed = it }
    // The daily maximum sounds harmless. What it means for a month must be seen before it is saved.
    val font = LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth().heightIn(min = (96 * font.coerceIn(1f, 1.5f)).dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (units == null) {
            val least = money.units(CUSTOM_MIN.toLong())
            val most = money.units(CUSTOM_MAX.toLong())
            when (PlanChoice(null, typed).wrongBy(money)) {
                -1 -> stringResource(R.string.at_least, least).let { LiveLine(it, it, wrong = true) }
                1 -> stringResource(R.string.at_most, most).let { LiveLine(it, it, wrong = true) }
                else -> LiveLine(stringResource(R.string.amount_range, least, most))
            }
        } else {
            val figures = planFigures(vm, state, units, changing)
            val month = money.text(twoDigits(figures.monthly))
            val total = money.text(figures.total)
            FitText(stringResource(R.string.month_about), 15, colors.onSurfaceVariant, FontWeight.Normal)
            FittedNumber(month, month, 32, 1.4f, color = colors.primary)
            val untilWhen = if (!changing && vm.draft.order.size >= BASE_MAX) stringResource(R.string.one_year)
            else stringResource(R.string.until_date, planEnd(vm, state, changing).long(appLocale()))
            LiveLine("$untilWhen: $total")
        }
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
                vm, R.drawable.ic_delete_fill, Accent.ROSE, stringResource(R.string.remove_saving),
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
