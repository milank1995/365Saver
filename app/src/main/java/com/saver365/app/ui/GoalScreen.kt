package com.saver365.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.data.GoalKind
import com.saver365.app.data.Settings
import com.saver365.app.logic.Stats
import kotlin.math.roundToInt

fun goalIcon(kind: GoalKind): Int = when (kind) {
    GoalKind.PHONE -> R.drawable.ic_goal_phone
    GoalKind.TRIP -> R.drawable.ic_flight
    GoalKind.BIKE -> R.drawable.ic_bike
    GoalKind.HOME -> R.drawable.ic_home
    GoalKind.STUDY -> R.drawable.ic_school
    GoalKind.WEDDING -> R.drawable.ic_wedding
    GoalKind.SAFE -> R.drawable.ic_health
    GoalKind.OTHER -> R.drawable.ic_star
}

private fun filledIcon(kind: GoalKind): Int = when (kind) {
    GoalKind.PHONE -> R.drawable.ic_goal_phone_fill
    GoalKind.TRIP -> R.drawable.ic_flight_fill
    GoalKind.BIKE -> R.drawable.ic_bike_fill
    GoalKind.HOME -> R.drawable.ic_home_fill
    GoalKind.STUDY -> R.drawable.ic_school_fill
    GoalKind.WEDDING -> R.drawable.ic_wedding_fill
    GoalKind.SAFE -> R.drawable.ic_health_fill
    GoalKind.OTHER -> R.drawable.ic_star_fill
}

private fun kindName(kind: GoalKind): Int = when (kind) {
    GoalKind.PHONE -> R.string.goal_phone
    GoalKind.TRIP -> R.string.goal_trip
    GoalKind.BIKE -> R.string.goal_bike
    GoalKind.HOME -> R.string.goal_home
    GoalKind.STUDY -> R.string.goal_study
    GoalKind.WEDDING -> R.string.goal_wedding
    GoalKind.SAFE -> R.string.goal_emergency
    GoalKind.OTHER -> R.string.goal_other
}

@Composable
fun goalName(settings: Settings): String =
    if (settings.goalKind == GoalKind.OTHER) settings.goalName.ifBlank { stringResource(R.string.goal) } else stringResource(kindName(settings.goalKind))

fun goalPercent(state: UiState, stats: Stats): Long =
    if (stats.saved >= state.settings.goalMinor) 100 else stats.saved * 100 / state.settings.goalMinor

/** What is missing for the next quarter of the goal. */
@Composable
fun goalStep(state: UiState, stats: Stats): String {
    val goal = state.settings.goalMinor
    val next = listOf(25, 50, 75, 100).firstOrNull { stats.saved * 100 < goal * it } ?: return stringResource(R.string.goal_done)
    // Rounded up, because the step is reached only with the whole amount.
    val missing = state.money.headline((goal * next + 99) / 100 - stats.saved, up = true)
    return if (next == 100) stringResource(R.string.goal_last_step, missing) else stringResource(R.string.goal_next_step, next.toString(), missing)
}

@Composable
fun GoalScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    if (state.settings.goalMinor <= 0) {
        NoGoal(vm, state, stats)
        return
    }
    GoalCard(vm, state, stats)
    if (stats.saved < state.settings.goalMinor) {
        Faster(state, stats)
        SoftButton(stringResource(R.string.extra_saving), R.drawable.ic_add, Modifier.padding(top = 12.dp)) { vm.panel = Panel.AddEntry(false) }
    }
}

@Composable
private fun NoGoal(vm: AppViewModel, state: UiState, stats: Stats) = GlassCard {
    Text(stringResource(R.string.goal_ask), fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
    Text(stringResource(R.string.could_up_to, state.money.headline(stats.total)), color = colors.onSurfaceVariant, fontSize = 15.sp, lineHeight = 22.sp)
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoalKind.entries.chunked(if (isTight()) 1 else 2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { kind ->
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(colors.surface)
                            .clickable(role = Role.Button) { vm.panel = Panel.EditGoal(kind, new = true) }
                            .heightIn(min = 72.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppIcon(filledIcon(kind), size = 26, tint = accentOf(kind).color)
                        FitText(stringResource(kindName(kind)), 14, colors.onSurface, FontWeight.SemiBold, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalCard(vm: AppViewModel, state: UiState, stats: Stats) {
    val goal = state.settings.goalMinor
    val kind = state.settings.goalKind
    val accent = accentOf(kind)
    val percent = "${goalPercent(state, stats)}%"
    val part = (stats.saved.toDouble() / goal).toFloat().coerceIn(0f, 1f)
    val days = stats.daysToGoal(goal)
    GlassCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeadLabel(null, goalName(state.settings), accent)
            CornerButton(stringResource(R.string.edit), R.drawable.ic_edit) { vm.panel = Panel.EditGoal(kind, new = false) }
        }
        Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // The goal itself fills up from the bottom.
            val following = rememberFollowing(part)
            val fill = rememberFill(vm)
            Box {
                AppIcon(filledIcon(kind), size = 120, tint = Color.White.copy(alpha = .14f))
                AppIcon(
                    filledIcon(kind),
                    Modifier.drawWithContent {
                        // The icons keep 8% of their box free at the top and at the bottom.
                        clipRect(top = size.height * (.92f - .84f * following.value * fill.value)) { this@drawWithContent.drawContent() }
                    },
                    size = 120, tint = accent.color,
                )
            }
            FitText(percent, 64, colors.onSurface, FontWeight.Bold, align = TextAlign.Center, maxScale = 1.2f)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                FitText(state.money.headline(stats.saved), 20, colors.onSurface, FontWeight.Bold, Modifier.weight(1f, fill = false).alignByBaseline())
                FitText(" / " + state.money.text(goal), 15, colors.onSurfaceVariant, FontWeight.Medium, Modifier.weight(1f, fill = false).alignByBaseline())
            }
            val status = when {
                stats.saved >= goal -> stringResource(R.string.goal_done)
                days == null -> stringResource(R.string.no_estimate_yet)
                else -> stats.goalDate(days)?.let { stringResource(R.string.goal_by, it.long(appLocale())) } ?: stringResource(R.string.goal_not_in_time)
            }
            Text(status, Modifier.padding(top = 4.dp), color = colors.onSurfaceVariant, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
        }
        Quarters(state, stats, accent)
    }
}

/** Four bars, one for each quarter of the goal. */
@Composable
private fun Quarters(state: UiState, stats: Stats, accent: Accent) {
    val goal = state.settings.goalMinor
    val color = accent.color
    val track = colors.outlineVariant
    Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (n in 1..4) {
            val part = (stats.saved.toDouble() * 4 / goal - (n - 1)).toFloat().coerceIn(0f, 1f)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).drawBehind {
                        drawRect(track)
                        drawRect(color, size = Size(size.width * part, size.height))
                    },
                )
                FitText(state.money.text(goal * n / 4), 12, if (part >= 1f) color else colors.onSurfaceVariant, if (part >= 1f) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

/** How much sooner the goal comes with a little extra every day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Faster(state: UiState, stats: Stats) {
    val goal = state.settings.goalMinor
    val days = stats.daysToGoal(goal)
    TitledBox(goalStep(state, stats)) {
        if (days == null || stats.today !in 0 until stats.challenge.length) return@TitledBox
        var tens by remember { mutableFloatStateOf(0f) }
        val extra = tens.roundToInt() * 10L
        val label = stringResource(R.string.want_sooner)
        val track = colors.outlineVariant
        val filled = colors.primary
        Slider(
            tens, { tens = it }, Modifier.semantics { contentDescription = label }, valueRange = 0f..20f, steps = 19,
            thumb = { Box(Modifier.size(26.dp).background(Color.White, CircleShape).border(4.dp, filled, CircleShape)) },
            track = {
                Box(
                    Modifier.fillMaxWidth().height(6.dp).drawBehind {
                        val round = CornerRadius(size.height / 2)
                        drawRoundRect(track, cornerRadius = round)
                        drawRoundRect(filled, size = Size(size.width * tens / 20f, size.height), cornerRadius = round)
                    },
                )
            },
        )
        val faster = stats.daysToGoal(goal, extra * state.country.unitMinor) ?: days
        val date = stats.goalDate(faster)?.long(appLocale())
        val text = when {
            extra == 0L -> label
            date == null -> stringResource(R.string.goal_not_in_time)
            faster == days -> stringResource(R.string.goal_by, date)
            else -> stringResource(R.string.sooner_by, date, countResource(R.plurals.days_count, days - faster))
        }
        val left = @Composable { FitText(stringResource(R.string.extra_per_day, state.money.units(extra)), 13, colors.onSurface, FontWeight.SemiBold) }
        val right = @Composable { modifier: Modifier ->
            FitText(text, 13, if (extra == 0L) colors.onSurfaceVariant else filled, if (extra == 0L) FontWeight.Normal else FontWeight.SemiBold, modifier, if (isTight()) TextAlign.Start else TextAlign.End)
        }
        // One line each, so that nothing below moves while the finger does.
        if (isTight()) Column(Modifier.fillMaxWidth()) { left(); right(Modifier) }
        else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { left(); Spacer(Modifier.width(12.dp)); right(Modifier.weight(1f)) }
    }
}

/** The amount of a goal, and for an existing goal also what it is for. */
@Composable
fun GoalPanel(panel: Panel.EditGoal, vm: AppViewModel, state: UiState, stats: Stats) {
    val money = state.money
    val old = state.settings
    var typed by rememberSaveable { mutableStateOf(if (panel.new || old.goalMinor <= 0) "" else money.input(old.goalMinor)) }
    var name by rememberSaveable { mutableStateOf(if (panel.new) "" else old.goalName) }
    val label = stringResource(R.string.amount_with_symbol, state.country.symbol)

    if (panel.new) {
        // "Something else" gets its name first.
        val title = if (panel.kind == GoalKind.OTHER) stringResource(R.string.goal_ask) else stringResource(R.string.goal_how_much, stringResource(kindName(panel.kind)))
        PanelHead(filledIcon(panel.kind), accentOf(panel.kind), title, small = true)
    } else {
        Text(
            stringResource(R.string.edit_goal), Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, bottom = 20.dp),
            fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Kinds(panel.kind) { vm.panel = panel.copy(kind = it) }
    }
    if (panel.kind == GoalKind.OTHER) {
        OutlinedTextField(
            name, { name = it.take(24) }, Modifier.fillMaxWidth().padding(top = 12.dp), singleLine = true, shape = RoundedCornerShape(16.dp),
            label = { Text(stringResource(R.string.goal_name)) },
        )
    }
    if (!panel.new) Spacer(Modifier.height(12.dp))
    AmountInput(state.country.symbol, typed, label, typeNow = panel.new) { typed = it }
    val goal = money.parse(typed)
    val date = goal?.let { stats.daysToGoal(it, orPlan = true) }?.let { stats.goalDate(it) }?.long(appLocale())
    when {
        goal == null -> LiveLine("")
        goal <= stats.saved -> LiveLine(stringResource(R.string.goal_done))
        date == null -> LiveLine(stringResource(R.string.goal_not_in_time))
        else -> LiveLine(stringResource(R.string.goal_by, date), date)
    }
    QuickAmounts(state, listOf(10_000L, 20_000L, 50_000L, 100_000L).map { it * state.country.unitMinor }, typed) { typed = it }
    PrimaryButton(stringResource(R.string.save), enabled = goal != null) { vm.saveGoal(panel.kind, name, typed) }
}

@Composable
private fun Kinds(chosen: GoalKind, onPick: (GoalKind) -> Unit) {
    val scale = LocalDensity.current.fontScale
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GoalKind.entries.chunked(if (isTight()) 2 else 4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { kind ->
                    val on = kind == chosen
                    val accent = accentOf(kind)
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).background(if (on) accent.tint(.09f) else colors.surfaceVariant)
                            .then(if (on) Modifier.border(2.dp, accent.color, shape) else Modifier)
                            .selectable(on, role = Role.RadioButton) { onPick(kind) }
                            .height((52 + 32 * scale).dp).padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    ) {
                        AppIcon(filledIcon(kind), size = 28, tint = accent.color)
                        FitText(stringResource(kindName(kind)), 13, if (on) accent.color else colors.onSurfaceVariant, if (on) FontWeight.SemiBold else FontWeight.Normal, align = TextAlign.Center)
                    }
                }
            }
        }
    }
}
