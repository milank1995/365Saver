package com.saver365.app.ui

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import com.saver365.app.R
import com.saver365.app.data.ThemeMode
import com.saver365.app.logic.CUSTOM_MAX
import com.saver365.app.logic.CUSTOM_MIN
import com.saver365.app.logic.Engine
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.Stats
import com.saver365.app.reminder.Reminder
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

fun timeText(minuteOfDay: Int): String {
    val hour = minuteOfDay / 60
    return String.format(Locale.ENGLISH, "%d:%02d %s", if (hour % 12 == 0) 12 else hour % 12, minuteOfDay % 60, if (hour < 12) "AM" else "PM")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelHost(vm: AppViewModel, state: UiState, stats: Stats?) {
    val panel = vm.panel ?: return
    val close = { vm.panel = null }
    val light = panelAccent(panel, state, stats).color
    when (panel) {
        is Panel.RemoveDay, is Panel.RemoveEntry, is Panel.ReplaceChallenge, is Panel.DaysReached, is Panel.GoalReached, is Panel.DeleteAll, is Panel.RestoreBackup ->
            Dialog(onDismissRequest = close) {
                Surface(shape = RoundedCornerShape(28.dp), color = colors.surface) {
                    // Scrolls when a big font makes the text longer than the screen.
                    Column(Modifier.fillMaxWidth().panelGlow(light).verticalScroll(rememberScrollState()).padding(20.dp)) { CenterPanel(panel, vm, state, stats) }
                }
            }
        else -> {
            val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val scope = rememberCoroutineScope()
            ModalBottomSheet(
                onDismissRequest = close, sheetState = sheet, containerColor = colors.surface, dragHandle = null,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), scrimColor = Color(0x9904120E),
            ) {
                PlainNavigationBar()
                Box(Modifier.fillMaxWidth().panelGlow(light)) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                    ) {
                        Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp).size(36.dp, 4.dp).background(colors.onSurface.copy(alpha = .2f), CircleShape))
                        SheetPanel(panel, vm, state, stats)
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp).size(44.dp).clip(CircleShape)
                            .clickable(role = Role.Button) { scope.launch { sheet.hide() }.invokeOnCompletion { if (!sheet.isVisible) close() } },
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
    is Panel.ReminderTime, is Panel.LighterPlan, is Panel.ReplaceChallenge, is Panel.DaysReached -> Accent.ORANGE
    is Panel.AutomaticBackup -> Accent.TEAL
    is Panel.RemoveDay, is Panel.RemoveEntry, is Panel.DeleteAll -> Accent.ROSE
    is Panel.EditGoal -> accentOf(panel.kind)
    is Panel.GoalReached -> accentOf(state.settings.goalKind)
    is Panel.RestoreBackup -> Accent.VIOLET
    is Panel.ThemeChoice, is Panel.HowItWorks, is Panel.Privacy -> Accent.GREEN
}

/** A sheet is its own window. Without this, Android tints its button bar by the phone's theme, not the app's. */
@Composable
private fun PlainNavigationBar() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { if (Build.VERSION.SDK_INT >= 29) window?.isNavigationBarContrastEnforced = false }
}

@Composable
private fun Title(text: String) =
    Text(text, Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 4.dp, bottom = 12.dp), fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

@Composable
private fun SheetPanel(panel: Panel, vm: AppViewModel, state: UiState, stats: Stats?) {
    val money = state.money
    val locale = appLocale()
    val close = { vm.panel = null }
    val gap = Modifier.padding(top = 12.dp)
    when (panel) {
        Panel.CustomPlan -> CustomPlanPanel(vm, state)

        is Panel.DayInfo -> if (stats != null) {
            val c = stats.challenge
            val day = c.days[panel.index]
            val date = Engine.dateOf(day.number, c.length)
            val amount = money.text(c.amountAt(panel.index))
            Title(c.dateAt(panel.index).long(locale))
            InfoRow(stringResource(R.string.random_day), "${date.dayOfMonth} ${date.monthName(locale)}")
            InfoRow(stringResource(R.string.day_number), day.number.toString())
            InfoRow(stringResource(R.string.amount), amount)
            val place = day.place
            InfoRow(stringResource(R.string.status), if (place != null) stringResource(R.string.status_saved) + ", " + placeName(place) else stringResource(R.string.status_pending))
            if (place != null) {
                PrimaryButton(stringResource(R.string.got_it), gap, onClick = close)
                SecondaryButton(stringResource(R.string.remove), gap) { vm.panel = Panel.RemoveDay(panel.index) }
            } else {
                Column(gap) { PlacePicker(state, vm::setPlace) }
                PrimaryButton(stringResource(R.string.confirm_saved, amount), gap) { vm.saveDay(panel.index) }
            }
        }

        is Panel.AddEntry -> if (stats != null) {
            var typed by rememberSaveable { mutableStateOf("") }
            var wrong by rememberSaveable { mutableStateOf(false) }
            Title(stringResource(if (panel.withdraw) R.string.withdrawal else R.string.extra_saving))
            OutlinedTextField(
                typed, { typed = it.take(13); wrong = false }, Modifier.fillMaxWidth().padding(bottom = 12.dp), singleLine = true,
                shape = RoundedCornerShape(12.dp), isError = wrong,
                label = { Text(stringResource(R.string.amount_with_symbol, state.country.symbol)) },
                supportingText = if (wrong) ({ Text(stringResource(R.string.invalid_amount)) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            PlacePicker(state, vm::setPlace)
            if (panel.withdraw) {
                val balance = maxOf(0L, stats.challenge.balances()[state.settings.place] ?: 0L)
                Muted(stringResource(R.string.balance_in_place, placeName(state.settings.place), money.text(balance)), gap)
            }
            PrimaryButton(stringResource(if (panel.withdraw) R.string.withdraw else R.string.add), gap) { wrong = !vm.addEntry(typed, panel.withdraw) }
        }

        is Panel.EditGoal -> if (stats != null) GoalPanel(panel, vm, state, stats)

        Panel.ReminderTime -> ReminderPanel(vm, state)

        Panel.ThemeChoice -> {
            Title(stringResource(R.string.theme))
            Column(gap, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(ThemeMode.SYSTEM to R.drawable.ic_phone, ThemeMode.LIGHT to R.drawable.ic_light, ThemeMode.DARK to R.drawable.ic_dark).forEach { (mode, icon) ->
                    ChoiceRow(stringResource(themeName(mode)), mode == state.settings.theme, leading = { AppIcon(icon, tint = colors.primary) }) { vm.setTheme(mode) }
                }
            }
        }

        Panel.AutomaticBackup -> {
            Title(stringResource(R.string.backup))
            Text(stringResource(R.string.backup_text))
            PrimaryButton(stringResource(R.string.got_it), gap, onClick = close)
        }

        Panel.HowItWorks -> {
            Title(stringResource(R.string.how_title))
            Step(R.drawable.ic_tap, stringResource(R.string.how_open))
            Step(R.drawable.ic_payments, stringResource(R.string.how_amount, money.units(Engine.amount(26, stats?.let { it.challenge.planAt(it.today) } ?: 365))))
            Step(R.drawable.ic_check, stringResource(R.string.how_once))
            Step(R.drawable.ic_schedule, stringResource(R.string.how_missed))
            Step(R.drawable.ic_restart, stringResource(R.string.how_smaller))
            PrimaryButton(stringResource(R.string.got_it), gap, onClick = close)
        }

        Panel.Privacy -> {
            Title(stringResource(R.string.privacy))
            Step(R.drawable.ic_phone, stringResource(R.string.privacy_phone))
            Step(R.drawable.ic_shield, stringResource(R.string.privacy_no_tracking))
            Step(R.drawable.ic_bank, stringResource(R.string.privacy_no_bank))
            PrimaryButton(stringResource(R.string.got_it), gap, onClick = close)
        }

        Panel.LighterPlan -> if (stats != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppIcon(R.drawable.ic_bulb, size = 30, tint = colors.primary)
                Title(stringResource(R.string.lighter_title))
            }
            Text(stringResource(R.string.lighter_text), Modifier.padding(vertical = 8.dp))
            val now = stats.challenge.nextPlan(stats.today)
            InfoRow(stringResource(R.string.max_per_day), money.units(now.toLong()) + " → " + money.units(LIGHT_MAX.toLong()))
            PrimaryButton(stringResource(R.string.lighter_yes), gap) { vm.useLighterPlan() }
            SecondaryButton(stringResource(R.string.lighter_no), gap, onClick = close)
        }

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
    PrimaryButton(stringResource(R.string.save), enabled = units != null) {
        vm.choice = PlanChoice(null, typed)
        vm.panel = null
    }
}

@Composable
private fun Step(icon: Int, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        AppIcon(icon, tint = colors.primary)
        Text(text, Modifier.weight(1f))
    }
}

@Composable
private fun ReminderPanel(vm: AppViewModel, state: UiState) {
    val context = LocalContext.current
    var minute by rememberSaveable { mutableIntStateOf(state.settings.reminderMinute) }
    val gap = Modifier.padding(top = 12.dp)
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) vm.setReminder(minute, timeText(minute)) else vm.reminderDenied()
    }
    Title(stringResource(R.string.reminder_question))
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(12.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(R.drawable.ic_notifications, tint = colors.primary)
        Column {
            Text(stringResource(R.string.reminder_text), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.notify_plain), fontSize = 14.sp)
        }
    }
    Segments(listOf(9 * 60, 13 * 60, 20 * 60, 21 * 60 + 30), minute, gap, label = { timeText(it) }) { minute = it }
    LinkRow(
        timeText(minute), gap, subtitle = stringResource(R.string.reminder_own_time),
        leading = { AppIcon(R.drawable.ic_schedule, tint = colors.primary) },
    ) { TimePickerDialog(context, { _, h, m -> minute = h * 60 + m }, minute / 60, minute % 60, false).show() }
    PrimaryButton(stringResource(R.string.reminder_start), gap) {
        if (Build.VERSION.SDK_INT >= 33 && !Reminder.hasPermission(context)) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.setReminder(minute, timeText(minute))
    }
    if (state.settings.reminderOn) SecondaryButton(stringResource(R.string.turn_off), gap) { vm.stopReminder() }
    else SecondaryButton(stringResource(R.string.not_now), gap) { vm.panel = null }
}

@Composable
private fun CenterPanel(panel: Panel, vm: AppViewModel, state: UiState, stats: Stats?) {
    val money = state.money
    val close = { vm.panel = null }
    val share = { vm.panel = null; vm.open(Screen.SHARE) }
    when (panel) {
        is Panel.RemoveDay -> if (stats != null) {
            Title(stringResource(R.string.remove_title))
            Text(stringResource(R.string.remove_lowers_total, money.text(stats.challenge.amountAt(panel.index))))
            YesNo(stringResource(R.string.remove), close) { vm.removeDay(panel.index) }
        }
        is Panel.RemoveEntry -> {
            val amount = panel.entry.amountMinor
            Title(stringResource(R.string.remove_title))
            Text(stringResource(if (amount > 0) R.string.remove_lowers_total else R.string.remove_raises_total, money.text(abs(amount))))
            YesNo(stringResource(R.string.remove), close) { vm.removeEntry(panel.entry) }
        }
        is Panel.ReplaceChallenge -> {
            Title(stringResource(R.string.replace_title))
            Text(stringResource(R.string.replace_text, (stats?.savedIndices?.size ?: 0).toString()))
            YesNo(stringResource(R.string.start_challenge), close) { vm.start() }
        }
        is Panel.DeleteAll -> {
            Title(stringResource(R.string.delete_title))
            Text(stringResource(R.string.delete_text))
            YesNo(stringResource(R.string.remove), close) { vm.deleteAll() }
        }
        is Panel.RestoreBackup -> {
            Title(stringResource(R.string.restore_title))
            Text(
                stringResource(
                    R.string.restore_text, (stats?.savedIndices?.size ?: 0).toString(),
                    panel.backup.days.count { it.place != null }.toString(),
                ),
            )
            YesNo(stringResource(R.string.restore), close) { vm.restore(panel.backup) }
        }
        is Panel.DaysReached -> Celebration(R.drawable.ic_trophy, Accent.ORANGE, stringResource(R.string.days_reached, panel.days.toString()), state, stats, close, share)
        is Panel.GoalReached -> Celebration(goalIcon(state.settings.goalKind), accentOf(state.settings.goalKind), stringResource(R.string.goal_done), state, stats, close, share)
        else -> Unit
    }
}

@Composable
private fun YesNo(yes: String, onNo: () -> Unit, onYes: () -> Unit) {
    ButtonPair(
        Modifier.padding(top = 20.dp),
        first = { SecondaryButton(stringResource(R.string.cancel), it, onClick = onNo) },
        second = { PrimaryButton(yes, it, onClick = onYes) },
    )
}

/** Falls once. Left out when the phone removes animations. */
@Composable
private fun Confetti(modifier: Modifier) {
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(2200, easing = LinearEasing)) }
    val palette = Accent.entries.map { it.color }
    Canvas(modifier.clipToBounds()) {
        val piece = Size(7.dp.toPx(), 11.dp.toPx())
        repeat(24) { i ->
            val x = size.width * ((i * 37 % 100) / 100f)
            val y = (fall.value * 1.7f - (i * 53 % 100) / 140f) * size.height
            rotate(fall.value * 360f + i * 40f, pivot = Offset(x, y)) {
                drawRect(palette[i % palette.size], topLeft = Offset(x - piece.width / 2, y - piece.height / 2), size = piece)
            }
        }
    }
}

@Composable
private fun Celebration(icon: Int, accent: Accent, title: String, state: UiState, stats: Stats?, onClose: () -> Unit, onShare: () -> Unit) {
    val saved = state.money.text(stats?.saved ?: 0L)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(124.dp), contentAlignment = Alignment.Center) {
            if (LocalMotion.current) Confetti(Modifier.matchParentSize())
            AppIcon(icon, size = 84, tint = accent.color)
        }
        Text(title, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Muted(stringResource(R.string.you_have_saved, saved), align = TextAlign.Center)
    }
    PrimaryButton(stringResource(R.string.next), Modifier.padding(top = 20.dp), onClick = onClose)
    SecondaryButton(stringResource(R.string.share_progress), Modifier.padding(top = 10.dp), icon = R.drawable.ic_share, onClick = onShare)
}
