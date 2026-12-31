package com.saver365.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

@Composable
fun GoalScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val money = state.money
    val c = stats.challenge
    val goal = state.settings.goalMinor
    val accent = accentOf(state.settings.goalKind)
    val locale = appLocale()

    if (goal <= 0) {
        Column(
            Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            AppIcon(R.drawable.ic_flag, size = 72, tint = Accent.BLUE.color)
            PrimaryButton(stringResource(R.string.choose_goal)) { vm.open(Screen.EDIT_GOAL) }
        }
        return
    }

    val part = (stats.saved.toFloat() / goal).coerceIn(0f, 1f)
    val days = stats.daysToGoal(goal)
    fun goalDate(needed: Int) = (stats.today.coerceAtLeast(0) + needed).takeIf { it < c.length }?.let { c.dateAt(it).long(locale) }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Ring(part, rememberFill(vm), state, stats)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(goalName(state.settings) + ", " + money.text(goal), Modifier.weight(1f, fill = false), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { vm.open(Screen.EDIT_GOAL) },
                contentAlignment = Alignment.Center,
            ) { AppIcon(R.drawable.ic_edit, size = 20, tint = colors.onSurfaceVariant, label = stringResource(R.string.choose_goal)) }
        }
        val status = when {
            part >= 1f -> stringResource(R.string.goal_done)
            days == null -> stringResource(R.string.no_estimate_yet)
            else -> goalDate(days)?.let { stringResource(R.string.goal_by, it) } ?: stringResource(R.string.goal_not_in_time)
        }
        Text(status, textAlign = TextAlign.Center)
    }

    SectionTitle(stringResource(R.string.milestones), Modifier)
    val steps = (1..4).map { goal * it / 4 }
    val reached = steps.map { stats.reachedOn(it) }
    val next = reached.indexOf(null)
    if (next >= 0) Muted(stringResource(R.string.next_milestone, money.text(steps[next] - stats.saved)), Modifier.padding(bottom = 10.dp))
    Row(Modifier.fillMaxWidth()) {
        steps.forEachIndexed { n, amount ->
            val day = reached[n]
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val shape = CircleShape
                val look = when {
                    day != null -> Modifier.background(accent.color, shape)
                    n == next -> Modifier.border(2.dp, accent.color, shape)
                    else -> Modifier.border(2.dp, colors.outlineVariant, shape)
                }
                Box(Modifier.size(width = 50.dp, height = 32.dp).then(look), contentAlignment = Alignment.Center) {
                    if (day != null) AppIcon(R.drawable.ic_check, size = 18, tint = colors.onPrimary)
                    else FitText("${(n + 1) * 25}%", 12, if (n == next) accent.color else colors.onSurfaceVariant, FontWeight.SemiBold, Modifier.padding(horizontal = 6.dp))
                }
                FitText(money.text(amount), 12, colors.onSurface, FontWeight.SemiBold, Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp))
                if (day != null) FitText(c.dateAt(day).dayMonth(locale), 12, colors.onSurfaceVariant, FontWeight.Normal, Modifier.padding(horizontal = 2.dp))
            }
        }
    }

    if (part < 1f && days != null && stats.today in 0 until c.length) {
        SectionTitle(stringResource(R.string.want_sooner))
        var steps10 by remember { mutableFloatStateOf(0f) }
        val extraUnits = steps10.roundToInt() * 10L
        Slider(steps10, { steps10 = it }, valueRange = 0f..20f, steps = 19)
        val tight = isTight()
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.extra_per_day, money.units(extraUnits)), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            val faster = stats.daysToGoal(goal, extraUnits * state.country.unitMinor) ?: days
            val text = if (extraUnits == 0L) stringResource(R.string.move_slider)
            else goalDate(faster)?.let { stringResource(R.string.sooner_by, it, countResource(R.plurals.days_count, days - faster)) } ?: stringResource(R.string.goal_not_in_time)
            Text(
                text, if (tight) Modifier.fillMaxWidth() else Modifier.weight(1f), fontSize = 14.sp, textAlign = if (tight) TextAlign.Start else TextAlign.End,
                color = if (extraUnits == 0L) colors.onSurfaceVariant else colors.primary,
                fontWeight = if (extraUnits == 0L) FontWeight.Normal else FontWeight.SemiBold,
            )
        }
    }
    SecondaryButton(stringResource(R.string.extra_saving), Modifier.padding(top = 20.dp), icon = R.drawable.ic_add) { vm.panel = Panel.AddEntry(false) }
}

@Composable
private fun Ring(part: Float, fillPart: State<Float>, state: UiState, stats: Stats) {
    val following = rememberFollowing(part)
    val track = colors.outlineVariant
    val fill = accentOf(state.settings.goalKind).color
    Box(Modifier.padding(vertical = 8.dp).size(204.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 14.dp.toPx()
            val box = Size(size.width - width, size.height - width)
            val corner = Offset(width / 2, width / 2)
            drawArc(track, 0f, 360f, false, corner, box, style = Stroke(width))
            val shown = following.value * fillPart.value
            if (shown > 0f) drawArc(fill, -90f, 360f * shown, false, corner, box, style = Stroke(width, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppIcon(goalIcon(state.settings.goalKind), size = 44, tint = fill)
            Text("${(part * 100).toInt()}%", fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold)
            Muted(state.money.text(stats.saved))
        }
    }
}

/** What the goal form holds until it is saved. */
class GoalForm(settings: Settings, amount: String) {
    var kind by mutableStateOf(settings.goalKind)
    var name by mutableStateOf(settings.goalName)
    var amount by mutableStateOf(amount)
}

@Composable
fun EditGoalScreen(form: GoalForm, state: UiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GoalKind.entries.chunked(if (isTight()) 2 else 4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { kind ->
                    val on = kind == form.kind
                    val shape = RoundedCornerShape(12.dp)
                    val accent = accentOf(kind)
                    Column(
                        Modifier.weight(1f).clip(shape)
                            .background(if (on) accent.tint(.09f) else colors.surface)
                            .border(if (on) 2.dp else 1.dp, if (on) accent.color else colors.outlineVariant, shape)
                            .selectable(on, role = Role.RadioButton) { form.kind = kind }
                            .heightIn(min = 84.dp).padding(horizontal = 2.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                    ) {
                        AppIcon(goalIcon(kind), size = 28, tint = accent.color)
                        Text(stringResource(kindName(kind)), fontSize = 12.sp, lineHeight = 15.sp, color = if (on) accent.color else colors.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (form.kind == GoalKind.OTHER) {
            OutlinedTextField(
                form.name, { form.name = it.take(24) }, Modifier.fillMaxWidth().padding(top = 8.dp),
                singleLine = true, shape = RoundedCornerShape(12.dp), label = { Text(stringResource(R.string.goal_name)) },
            )
        }
        OutlinedTextField(
            form.amount, { form.amount = it.take(13) }, Modifier.fillMaxWidth().padding(top = 8.dp),
            singleLine = true, shape = RoundedCornerShape(12.dp),
            label = { Text(stringResource(R.string.amount_with_symbol, state.country.symbol)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        val quick = listOf(10_000L, 20_000L, 50_000L, 100_000L).map { it * state.country.unitMinor }
        Segments(quick, state.money.parse(form.amount), label = { state.money.text(it) }) { form.amount = state.money.input(it) }
    }
}
