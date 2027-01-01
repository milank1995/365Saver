package com.saver365.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.min
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.MonthSum
import com.saver365.app.logic.Stats
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

private val Pending = Accent.ORANGE

private val Gap = 4.dp

/**
 * All heights of the page besides the days of the month, which get the rest. They only depend on the phone and its font, so no month moves the page.
 * With little room the gaps get smaller first: [tight] goes from 0 up to 1.
 */
private class Heights(font: Float, tight: Float) {
    private val gap = { normal: Int, least: Int -> normal - (normal - least) * tight }
    private fun line(size: Int, most: Float, font: Float): Dp = (size * 1.35f * font.coerceIn(1f, most)).dp

    val top = 8.dp
    val bottom = gap(12, 6).dp
    val cardPad = gap(20, 10).dp
    val head = maxOf(44.dp, line(15, 2f, font))
    val numberSize = gap(52, 38).toInt()
    val longNumberSize = gap(36, 32).toInt()
    val number = (gap(60, 44) * font.coerceIn(1f, 1.2f)).dp
    val sub = (gap(20, 15) + 26 * font).dp
    val weekTop = gap(10, 4).dp
    val week = line(13, 1.4f, font)
    val weekBottom = gap(6, 3).dp
    val stripTop = gap(16, 8).dp
    val stripPad = gap(5, 3).dp
    val stripBox = gap(34, 20).dp
    val stripGap = gap(8, 4).dp
    val stripName = line(12, 1.4f, font)

    val all: Dp = top + bottom + cardPad * 2 + head + number + sub + weekTop + week + weekBottom + stripTop + stripPad * 2 + stripBox + stripGap + stripName
}

/** The days of a month with six weeks, each row [row] high. A month with fewer weeks gets higher rows, so the card keeps its height. */
private fun sixWeeks(row: Int, font: Float): Dp = (row * 6 * cellScale(font)).dp + Gap * 5
private fun cellScale(font: Float) = font.coerceIn(1f, 1.25f)

private const val GOOD_ROW = 38
/** With an ad the rows never get lower than this. */
private const val ROW_WITH_AD = 32
/** Below this the page has to scroll. */
private const val LOWEST_ROW = 26

/** If the page can give up the room for an ad without scrolling. [space] is what it has without one. */
fun calendarHasRoom(font: Float, space: Dp, ad: Dp): Boolean = ad > 0.dp && space - ad - Heights(font, 1f).all >= sixWeeks(ROW_WITH_AD, font)

/** Never scrolls, except with a very large font on a small phone. [slot] is what an ad would take, see [calendarHasRoom]. */
@Composable
fun CalendarScreen(vm: AppViewModel, state: UiState, stats: Stats, slot: Dp) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val font = LocalDensity.current.fontScale
    val space = if (calendarHasRoom(font, maxHeight, slot)) maxHeight - slot else maxHeight
    val normal = Heights(font, 0f)
    val missing = sixWeeks(GOOD_ROW, font) - (space - normal.all)
    val heights = if (missing <= 0.dp) normal else Heights(font, (missing / (normal.all - Heights(font, 1f).all)).coerceAtMost(1f))
    val left = space - heights.all
    val fits = left >= sixWeeks(LOWEST_ROW, font)
    // On a tall phone or a tablet the days do not become long strips.
    val cell = (maxWidth - 32.dp - 40.dp - Gap * 6) / 7
    val days = if (fits) min(left, cell * 1.5f * 5 + Gap * 4) else sixWeeks(GOOD_ROW, font)
    Column(
        Modifier.fillMaxWidth().height(space).then(if (fits) Modifier else Modifier.verticalScroll(rememberScrollState()))
            .padding(start = 16.dp, end = 16.dp, top = heights.top, bottom = heights.bottom),
    ) {
        MonthCard(vm, state, stats, heights, days)
        if (fits) Spacer(Modifier.weight(1f))
        MonthStrip(vm, state, stats.calendar, vm.monthOffset.coerceIn(0, stats.calendar.size - 1), heights)
        if (fits) Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun MonthCard(vm: AppViewModel, state: UiState, stats: Stats, heights: Heights, days: Dp) {
    val locale = appLocale()
    val months = stats.calendar
    val shown = vm.monthOffset.coerceIn(0, months.size - 1)
    val month = months[shown]
    val accent = accentOf(month.first.month)

    GlassCard(
        // A sideways swipe anywhere on the card changes the month.
        Modifier.pointerInput(shown, months.size) {
            var moved = 0f
            detectHorizontalDragGestures(
                onDragStart = { moved = 0f },
                onDragEnd = { if (abs(moved) > 50.dp.toPx()) vm.monthOffset = (shown + if (moved < 0) 1 else -1).coerceIn(0, months.size - 1) },
            ) { change, by -> change.consume(); moved += by }
        },
        padding = PaddingValues(horizontal = 20.dp, vertical = heights.cardPad),
    ) {
        Row(Modifier.fillMaxWidth().height(heights.head), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeadLabel(null, "${month.first.monthName(locale)} ${month.first.year}", accent)
            RoundIcon(Tap.PREVIOUS_MONTH, R.drawable.ic_prev, stringResource(R.string.previous_month), shown > 0) { vm.monthOffset = shown - 1 }
            RoundIcon(Tap.NEXT_MONTH, R.drawable.ic_next, stringResource(R.string.next_month), shown < months.size - 1) { vm.monthOffset = shown + 1 }
        }
        val target = if (month.saved > 0) month.saved else month.possible
        val number by rememberFollowingNumber(target, state.country.unitMinor)
        FittedNumber(
            state.money.text(number), state.money.text(target), if (state.money.text(target).length > 9) heights.longNumberSize else heights.numberSize, 1.2f,
            Modifier.fillMaxWidth().height(heights.number),
        )
        MonthLine(state, month, accent, Modifier.fillMaxWidth().height(heights.sub))
        MonthDays(vm, state, stats, month, accent, heights, days)
    }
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
                FitText(countResource(R.plurals.count_saved, month.savedDays), 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f, fill = false), maxScale = 1.3f)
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
private fun MonthDays(vm: AppViewModel, state: UiState, stats: Stats, month: MonthSum, accent: Accent, heights: Heights, height: Dp) {
    val c = stats.challenge
    val biggest = remember(c) { c.days.indices.maxOf { c.amountAt(it) } }
    val color = accent.color
    val saved = stringResource(R.string.status_saved)
    val pending = stringResource(R.string.status_pending)
    val open = stringResource(R.string.tap_to_open)
    val orange = Pending.color
    val white = colors.onSurface
    val dark = colors.onPrimary

    fun lookOf(date: LocalDate): Look {
        val i = c.indexOf(date)
        val number = date.dayOfMonth.toString()
        val day = c.days.getOrNull(i) ?: return Look(number, null, white.copy(alpha = .22f), Color.Transparent, false, false, false, number, null)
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
            color = if (day.saved) (if (strength < .5f) white else dark) else if (late) orange else if (today) white else white.copy(alpha = .65f),
            back = if (day.saved) color.copy(alpha = strength).compositeOver(CardWell) else if (late) Color.Transparent else white.copy(alpha = if (today) .11f else .06f),
            pending = late, today = today, closedToday = today && !day.saved, spoken = spoken,
            onTap = if (known) ({ vm.panel = Panel.DayInfo(i) }) else if (today) ({ vm.openTab(Screen.TODAY) }) else null,
        )
    }

    val length = month.first.lengthOfMonth()
    val lead = month.first.dayOfWeek.value - 1
    val weeks = (lead + length + 6) / 7
    val looks = (1..length).map { lookOf(month.first.withDayOfMonth(it)) }
    // Two lines of text need 30 dp. In lower rows they get a little smaller.
    val row = (height - Gap * (weeks - 1)) / weeks
    val scale = min(cellScale(LocalDensity.current.fontScale), row / 31.dp)
    val pop = rememberPop(vm, month.first)

    Row(Modifier.fillMaxWidth().padding(top = heights.weekTop, bottom = heights.weekBottom).height(heights.week), horizontalArrangement = Arrangement.spacedBy(Gap)) {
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
        Column(Modifier.fillMaxWidth().height(height), verticalArrangement = Arrangement.spacedBy(Gap)) {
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
            .then(if (look.today) Modifier.border(2.dp, colors.onSurface, shape) else Modifier)
            .then(if (look.onTap != null) Modifier.tappable(Tap.CALENDAR_DAY, onClick = look.onTap) else Modifier)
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
    val white = colors.onSurface
    return drawBehind {
        val out = 1.5.dp.toPx()
        drawRoundRect(
            white, Offset(-out, -out), Size(size.width + 2 * out, size.height + 2 * out), CornerRadius(10.dp.toPx() + out),
            alpha = .3f * sin(pulse.value * PI.toFloat()), style = Stroke(out * 2),
        )
    }
}

/** All months of the challenge next to each other. Each one fills up with what was saved in it. */
@Composable
private fun MonthStrip(vm: AppViewModel, state: UiState, months: List<MonthSum>, shown: Int, heights: Heights) {
    val locale = appLocale()
    Row(Modifier.fillMaxWidth().padding(top = heights.stripTop), horizontalArrangement = Arrangement.spacedBy(Gap)) {
        months.forEachIndexed { n, month ->
            val on = n == shown
            val color = accentOf(month.first.month).color
            val spoken = "${month.first.monthName(locale)} ${month.first.year}, ${state.money.text(month.saved)}"
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).choosable(Tap.CALENDAR_MONTH, on, role = Role.Tab) { vm.monthOffset = n }
                    .padding(vertical = heights.stripPad).semantics { contentDescription = spoken },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(heights.stripGap),
            ) {
                Box(
                    Modifier.widthIn(max = 26.dp).fillMaxWidth().height(heights.stripBox)
                        .then(if (on) Modifier.border(2.dp, colors.onSurface, RoundedCornerShape(10.dp)) else Modifier)
                        .padding(3.dp).clip(RoundedCornerShape(7.dp)).background(palette.emptyMonth)
                        .drawBehind {
                            if (month.saved > 0) {
                                val high = size.height * maxOf(.12f, month.saved.toFloat() / month.possible)
                                drawRect(color, Offset(0f, size.height - high), Size(size.width, high))
                            }
                        },
                )
                // Hindi month names have no clear first letter, so the number stands for them.
                val name = if (locale.language == "hi") month.first.monthValue.toString() else month.first.monthName(locale).take(1)
                FitText(name, 12, if (on) colors.onSurface else colors.onSurfaceVariant, if (on) FontWeight.Bold else FontWeight.Normal, Modifier.height(heights.stripName), maxScale = 1.4f)
            }
        }
    }
}
