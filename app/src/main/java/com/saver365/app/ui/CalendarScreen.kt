package com.saver365.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.saver365.app.R
import com.saver365.app.logic.MonthSum
import com.saver365.app.logic.Stats
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Pending = Accent.ORANGE

/** Below the colour of a saved day. A small amount lets more of it through. */
private val Below = Color(0xFF1F4238)
private val Gap = 4.dp

@Composable
fun CalendarScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val locale = appLocale()
    val months = stats.calendar
    val shown = vm.monthOffset.coerceIn(0, months.size - 1)
    val month = months[shown]
    val accent = accentOf(month.first.month)
    val scale = LocalDensity.current.fontScale

    GlassCard(
        // A sideways swipe anywhere on the card changes the month.
        Modifier.pointerInput(shown, months.size) {
            var moved = 0f
            detectHorizontalDragGestures(
                onDragStart = { moved = 0f },
                onDragEnd = { if (abs(moved) > 50.dp.toPx()) vm.monthOffset = (shown + if (moved < 0) 1 else -1).coerceIn(0, months.size - 1) },
            ) { change, by -> change.consume(); moved += by }
        },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeadLabel(null, "${month.first.monthName(locale)} ${month.first.year}", accent)
            RoundIcon(R.drawable.ic_prev, stringResource(R.string.previous_month), shown > 0) { vm.monthOffset = shown - 1 }
            RoundIcon(R.drawable.ic_next, stringResource(R.string.next_month), shown < months.size - 1) { vm.monthOffset = shown + 1 }
        }
        val target = if (month.saved > 0) month.saved else month.possible
        val number by rememberFollowingNumber(target, state.country.unitMinor)
        FittedNumber(
            state.money.text(number), state.money.text(target), if (state.money.text(target).length > 9) 36 else 52, 1.2f,
            Modifier.fillMaxWidth().height((60 * scale.coerceIn(1f, 1.2f)).dp),
        )
        MonthLine(state, month, accent, Modifier.fillMaxWidth().height((20 + 26 * scale).dp))
        MonthDays(vm, state, stats, month, accent)
    }
    MonthStrip(vm, state, months, shown)
}

/** Always the same height, with or without savings. */
@Composable
private fun MonthLine(state: UiState, month: MonthSum, accent: Accent, modifier: Modifier) {
    if (month.saved <= 0) {
        Box(modifier) { FitText(stringResource(R.string.month_could), 15, colors.onSurfaceVariant, FontWeight.Normal) }
        return
    }
    val track = colors.outlineVariant
    val color = accent.color
    Column(modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(6.dp).drawBehind {
                val round = CornerRadius(size.height / 2)
                drawRoundRect(track, cornerRadius = round)
                drawRoundRect(color, size = Size(maxOf(size.height, size.width * month.saved / month.possible), size.height), cornerRadius = round)
            },
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val square = RoundedCornerShape(3.dp)
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).background(color, square))
                FitText(stringResource(R.string.count_saved, month.savedDays.toString()), 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f, fill = false), maxScale = 1.3f)
                if (month.pendingDays > 0) {
                    Box(Modifier.padding(start = 8.dp).size(10.dp).dashed(Pending.color, 3.dp, 1.5.dp))
                    FitText(stringResource(R.string.count_pending, month.pendingDays.toString()), 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f, fill = false), maxScale = 1.3f)
                }
            }
            FitText(state.money.text(month.possible), 13, colors.onSurfaceVariant, FontWeight.Normal, maxScale = 1.3f)
        }
    }
}

private fun Modifier.dashed(color: Color, corner: Dp, line: Dp): Modifier = drawBehind {
    val width = line.toPx()
    val dash = 3.dp.toPx()
    drawRoundRect(
        color, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), CornerRadius(corner.toPx() - width / 2),
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

/** What one square of the month looks like. */
private class Look(val number: String, val value: String?, val color: Color, val back: Color, val pending: Boolean, val today: Boolean, val closedToday: Boolean, val spoken: String, val onTap: (() -> Unit)?)

@Composable
private fun MonthDays(vm: AppViewModel, state: UiState, stats: Stats, month: MonthSum, accent: Accent) {
    val c = stats.challenge
    val biggest = remember(c) { c.days.indices.maxOf { c.amountAt(it) } }
    val color = accent.color
    val saved = stringResource(R.string.status_saved)
    val pending = stringResource(R.string.status_pending)
    val open = stringResource(R.string.tap_to_open)
    val orange = Pending.color

    fun lookOf(date: LocalDate): Look {
        val i = c.indexOf(date)
        val number = date.dayOfMonth.toString()
        val day = c.days.getOrNull(i) ?: return Look(number, null, Color.White.copy(alpha = .22f), Color.Transparent, false, false, false, number, null)
        val today = i == stats.today
        val late = i < stats.today && !day.saved
        val known = i < stats.today || day.opened || day.saved
        val share = c.amountAt(i).toFloat() / biggest
        val strength = if (share > .66f) 1f else if (share > .33f) .8f else .34f
        val value = if (known) state.money.number(c.amountAt(i)) else "?"
        val spoken = when {
            known -> "$number, $value, ${if (day.saved) saved else pending}"
            today -> "$number, $open"
            else -> number
        }
        return Look(
            number, value,
            color = if (day.saved) (if (strength < .5f) Color.White else Night) else if (late) orange else if (today) Color.White else Color.White.copy(alpha = .65f),
            back = if (day.saved) color.copy(alpha = strength).compositeOver(Below) else if (late) Color.Transparent else Color.White.copy(alpha = if (today) .11f else .06f),
            pending = late, today = today, closedToday = today && !day.saved, spoken = spoken,
            onTap = if (known) ({ vm.panel = Panel.DayInfo(i) }) else if (today) ({ vm.openTab(Screen.TODAY) }) else null,
        )
    }

    val length = month.first.lengthOfMonth()
    val lead = month.first.dayOfWeek.value - 1
    val weeks = (lead + length + 6) / 7
    val looks = (1..length).map { lookOf(month.first.withDayOfMonth(it)) }
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.25f)
    val pop = rememberPop(vm, month.first)

    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(Gap)) {
        LocalTexts.current.getStringArray(R.array.weekdays).forEach {
            FitText(it, 13, colors.onSurfaceVariant, FontWeight.Medium, Modifier.weight(1f), TextAlign.Center, maxScale = 1.4f)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // One text size for the whole month, small enough for its longest amount.
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer(1)
        val room = with(density) { ((maxWidth - Gap * 6) / 7 - 2.dp).toPx() }
        val largest = with(density) { (13.dp * scale).toSp() }
        val longest = looks.maxOf { it.value?.length ?: 0 }
        val size = remember(longest, room, largest) {
            val width = measurer.measure("8".repeat(longest.coerceAtLeast(1)), TextStyle(fontSize = largest, fontWeight = FontWeight.SemiBold)).size.width
            if (width <= room) largest else largest * (room / width)
        }
        // A month with six weeks gets lower rows, so the card keeps its height.
        Column(Modifier.fillMaxWidth().height((if (isTall()) 288.dp else 248.dp) * scale), verticalArrangement = Arrangement.spacedBy(Gap)) {
            for (week in 0 until weeks) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    for (column in 0 until 7) {
                        val place = week * 7 + column
                        val look = looks.getOrNull(place - lead)
                        if (look == null) Spacer(Modifier.weight(1f))
                        else DayCell(look, size, with(density) { (11.dp * scale).toSp() }, Modifier.weight(1f).fillMaxHeight().popping(pop, place))
                    }
                }
            }
        }
    }
}

private val PopEasing = CubicBezierEasing(.2f, 1.4f, .4f, 1f)

/** The days come up one after the other. Only their layers change, nothing is laid out again. */
private fun Modifier.popping(pop: State<Float>, place: Int): Modifier = graphicsLayer {
    val part = ((pop.value * POP_MS - place * 11f) / 320f).coerceIn(0f, 1f)
    alpha = part
    scaleX = .6f + .4f * PopEasing.transform(part)
    scaleY = scaleX
}

@Composable
private fun DayCell(look: Look, size: TextUnit, small: TextUnit, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.then(if (look.closedToday) Modifier.beating() else Modifier)
            .clip(shape).background(look.back)
            .then(if (look.pending) Modifier.dashed(Pending.color, 10.dp, 1.5.dp) else Modifier)
            .then(if (look.today) Modifier.border(2.dp, Color.White, shape) else Modifier)
            .then(if (look.onTap != null) Modifier.clickable(role = Role.Button, onClick = look.onTap) else Modifier)
            .clearAndSetSemantics { contentDescription = look.spoken },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(look.number, color = look.color, fontSize = small, lineHeight = small * 1.25f, maxLines = 1, softWrap = false)
        if (look.value != null) Text(look.value, color = look.color, fontSize = size, lineHeight = size * 1.25f, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

/** Today calls for a tap until it is saved. */
@Composable
private fun Modifier.beating(): Modifier {
    val pulse = rememberPulse()
    return drawBehind {
        val out = 1.5.dp.toPx()
        drawRoundRect(
            Color.White, Offset(-out, -out), Size(size.width + 2 * out, size.height + 2 * out), CornerRadius(10.dp.toPx() + out),
            alpha = .3f * sin(pulse.value * PI.toFloat()), style = Stroke(out * 2),
        )
    }
}

/** All months of the challenge next to each other. Each one fills up with what was saved in it. */
@Composable
private fun MonthStrip(vm: AppViewModel, state: UiState, months: List<MonthSum>, shown: Int) {
    val locale = appLocale()
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(Gap)) {
        months.forEachIndexed { n, month ->
            val on = n == shown
            val color = accentOf(month.first.month).color
            val spoken = "${month.first.monthName(locale)} ${month.first.year}, ${state.money.text(month.saved)}"
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).selectable(on, role = Role.Tab) { vm.monthOffset = n }
                    .heightIn(min = 60.dp).padding(vertical = 5.dp).semantics { contentDescription = spoken },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.widthIn(max = 26.dp).fillMaxWidth().height(34.dp)
                        .then(if (on) Modifier.border(2.dp, Color.White, RoundedCornerShape(10.dp)) else Modifier)
                        .padding(3.dp).clip(RoundedCornerShape(7.dp)).background(colors.surfaceVariant)
                        .drawBehind {
                            if (month.saved > 0) {
                                val high = size.height * maxOf(.12f, month.saved.toFloat() / month.possible)
                                drawRect(color, Offset(0f, size.height - high), Size(size.width, high))
                            }
                        },
                )
                // Hindi month names have no clear first letter, so the number stands for them.
                val name = if (locale.language == "hi") month.first.monthValue.toString() else month.first.monthName(locale).take(1)
                FitText(name, 12, if (on) Color.White else colors.onSurfaceVariant, if (on) FontWeight.Bold else FontWeight.Normal, maxScale = 1.4f)
            }
        }
    }
}
