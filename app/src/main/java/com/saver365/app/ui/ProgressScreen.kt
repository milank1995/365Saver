package com.saver365.app.ui

import com.saver365.app.logic.BASE_MAX
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.Growth
import com.saver365.app.logic.Stats
import java.time.YearMonth

private enum class ChartView(val label: Int) { SO_FAR(R.string.chart_so_far), YEAR(R.string.chart_year), MONTHS(R.string.chart_months) }

@Composable
fun ProgressScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val c = stats.challenge
    if (stats.nothingYet) {
        FirstCard(vm, state, stats)
        TitledBox(stringResource(R.string.dots_colour)) { YearGrid(stats) }
        Entries(vm, state, stats)
        TextButton(reported(Tap.EXTRA) { vm.panel = Panel.AddEntry(false) }, Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(stringResource(R.string.saved_before), Modifier.padding(vertical = 6.dp), color = colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
        return
    }
    TotalCard(vm, state, stats)
    ButtonPair(
        Modifier.padding(top = 12.dp), gap = 12,
        first = { SoftButton(Tap.EXTRA, stringResource(R.string.extra_saving), R.drawable.ic_add, it) { vm.panel = Panel.AddEntry(false) } },
        second = { SoftButton(Tap.WITHDRAWAL, stringResource(R.string.withdrawal), R.drawable.ic_remove, it, stats.saved > 0) { vm.panel = Panel.AddEntry(true) } },
    )
    Figures(state, stats)
    TitledBox(countResource(R.plurals.your_days, c.length)) { YearGrid(stats) }
    KeptIn(state, stats)
    Entries(vm, state, stats)
}

// The card

/** Nothing is saved yet. The number says so; the line and the chart show what the plan can bring. */
@Composable
private fun FirstCard(vm: AppViewModel, state: UiState, stats: Stats) = GlassCard {
    val c = stats.challenge
    val money = state.money
    val locale = appLocale()
    val finger = remember(stats) { Finger() }
    val growth = remember(stats) { Growth(stats, wholeYear = true) }
    CardHead { HeadLabel(R.drawable.ic_savings, stringResource(R.string.total_saved), Accent.GREEN) }
    val possible = if (c.length >= BASE_MAX) stringResource(R.string.possible_in_year, money.headline(stats.total))
    else stringResource(R.string.possible_until, money.headline(stats.total), c.end.long(locale))
    Reading(finger, growth.values, money::headline, 0L, possible, colors.onSurface) { stringResource(R.string.possible_by, c.dateAt(it).long(locale)) }
    GrowthChart(vm, growth, finger, money::headline, hollowEnd = true)
    ChartEnds(vm, c.start.dayMonth(locale), c.end.dayMonth(locale))
    val day = c.days.getOrNull(stats.today)
    val gap = Modifier.padding(top = 16.dp)
    when {
        stats.today < 0 && vm.canStartToday(c) ->
            PrimaryButton(Tap.START_TODAY, stringResource(R.string.start_today), gap, icon = R.drawable.ic_tap) { vm.startToday(); vm.openTab(Screen.TODAY) }
        day?.opened == true ->
            PrimaryButton(Tap.GO_TO_TODAY, stringResource(R.string.save_todays, money.text(c.amountAt(stats.today))), gap, icon = R.drawable.ic_check) { vm.openTab(Screen.TODAY) }
        else ->
            PrimaryButton(Tap.GO_TO_TODAY, stringResource(if (stats.today > 0) R.string.open_todays else R.string.open_first_day), gap, icon = R.drawable.ic_tap) { vm.openTab(Screen.TODAY) }
    }
}

@Composable
private fun TotalCard(vm: AppViewModel, state: UiState, stats: Stats) = GlassCard {
    val c = stats.challenge
    val money = state.money
    val locale = appLocale()
    var view by rememberSaveable { mutableStateOf(ChartView.SO_FAR) }
    val finger = remember(stats, view) { Finger() }
    val growth = remember(stats, view) { Growth(stats, wholeYear = view == ChartView.YEAR) }
    CardHead {
        HeadLabel(R.drawable.ic_savings, stringResource(R.string.total_saved), Accent.GREEN)
        CornerButton(Tap.SHARE, stringResource(R.string.share), R.drawable.ic_share) { vm.open(Screen.SHARE) }
    }
    val rest = when {
        stats.today >= c.length || c.days.last().saved ->
            stringResource(R.string.challenge_over) + ", " + countResource(R.plurals.consistency_text, c.length, c.length.toString(), stats.savedIndices.size.toString())
        stats.daysSoFar > 0 -> stringResource(R.string.estimate, c.end.long(locale), money.headline(stats.estimate))
        else -> ""
    }
    // The size of the number is made for the largest one that any of the charts can show.
    val widest = maxOf(stats.saved, stats.estimate, stats.cumulative.maxOrNull() ?: 0L)
    val number = @Composable { values: List<Long>, line: @Composable (Int) -> String ->
        Reading(finger, values, money::headline, stats.saved, rest, colors.onSurface, widest, line)
    }
    if (view == ChartView.MONTHS) {
        val months = stats.months.map { (key, _) -> YearMonth.of(key / 100, key % 100).atDay(1) }
        val values = stats.months.map { it.second }
        number(values) { "${months[it].monthName(locale)} ${months[it].year}" }
        MonthBars(vm, months, values, finger, money::headline)
        ChartEnds(vm, null, null)
    } else {
        number(growth.values) {
            val date = c.dateAt(growth.dayAt(it)).long(locale)
            if (growth.isEstimate(it)) stringResource(R.string.possible_by, date) else date
        }
        GrowthChart(vm, growth, finger, money::headline)
        val first = if (growth.dayAt(1) == 0) money.text(0) else c.start.dayMonth(locale)
        ChartEnds(vm, first, c.dateAt(growth.dayAt(growth.values.size - 1)).dayMonth(locale))
    }
    Segments(Tap.CHART_VIEW, ChartView.entries, view, Modifier.padding(top = 16.dp), back = CardGroove, label = { stringResource(it.label) }) { view = it }
}

@Composable
private fun CardHead(content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().height((36 * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)).dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = content,
)

/**
 * The big number and the line under it. Only these two texts change while a finger is on the chart. Both have a fixed height,
 * and the size of the number is made for [widest], so the card cannot move.
 */
@Composable
private fun Reading(
    finger: Finger, values: List<Long>, text: (Long) -> String, rest: Long, restLine: String, color: Color,
    widest: Long = maxOf(rest, values.maxOrNull() ?: 0L), line: @Composable (Int) -> String,
) {
    val at = finger.at?.coerceIn(0, values.size - 1)
    val scale = LocalDensity.current.fontScale
    val longest = text(widest)
    Column {
        FittedNumber(
            text(if (at == null) rest else values[at]), longest, if (longest.length > 9) 36 else 52, 1.2f,
            Modifier.fillMaxWidth().height((60 * scale.coerceIn(1f, 1.2f)).dp), color,
        )
        Box(Modifier.fillMaxWidth().height((22 * scale).dp), contentAlignment = Alignment.CenterStart) {
            // A date is short and always fits, so it needs no measuring while the finger moves.
            if (at != null && scale <= 1.3f) Text(line(at), color = colors.onSurfaceVariant, fontSize = 15.sp, maxLines = 1, softWrap = false)
            else FitText(if (at == null) restLine else line(at), 15, colors.onSurfaceVariant, FontWeight.Normal)
        }
    }
}

/** The first and the last date below the chart, and between them a hint until the chart was used once. */
@Composable
private fun ChartEnds(vm: AppViewModel, from: String?, to: String?) {
    val scale = LocalDensity.current.fontScale
    Row(Modifier.fillMaxWidth().padding(top = 4.dp).height((24 * scale).dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (from == null || to == null) return@Row
        FitText(from, 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f))
        if (!vm.chartUsed) {
            Box(Modifier.background(colors.surfaceVariant, CircleShape).padding(horizontal = 10.dp, vertical = 2.dp)) {
                FitText(stringResource(R.string.slide_to_explore), 13, colors.onSurface, FontWeight.Normal, maxScale = 1.3f)
            }
        }
        FitText(to, 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f), TextAlign.End)
    }
}

// Below the card

@Composable
private fun Figures(state: UiState, stats: Stats) {
    val c = stats.challenge
    val big = stats.biggestIndex
    val figures: List<@Composable (Modifier) -> Unit> = listOf(
        { Figure(countResource(R.plurals.days_count, stats.streak), stringResource(R.string.streak), countResource(R.plurals.streak_best, stats.bestStreak), R.drawable.ic_fire, Accent.ORANGE, it) },
        { Figure(stringResource(R.string.part_of, stats.savedIndices.size.toString(), stats.daysSoFar.toString()), stringResource(R.string.consistency), if (stats.pending.isEmpty()) "" else stringResource(R.string.count_pending, stats.pending.size.toString()), R.drawable.ic_check_circle, Accent.GREEN, it) },
        { Figure(state.money.text(if (big == null) 0 else c.amountAt(big)), stringResource(R.string.biggest_saved), if (big == null) "" else c.dateAt(big).long(appLocale()), R.drawable.ic_trophy, Accent.VIOLET, it) },
        { Figure(state.money.headline(stats.average), stringResource(R.string.daily_average), stringResource(R.string.on_saved_days), R.drawable.ic_chart, Accent.BLUE, it) },
    )
    figures.chunked(if (isTight()) 1 else 2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(top = 12.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun Figure(value: String, label: String, note: String, icon: Int, accent: Accent, modifier: Modifier) = Column(
    modifier.flatBox(RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AppIcon(icon, size = 18, tint = accent.color)
        Text(label, color = accent.color, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    }
    Text(value, Modifier.padding(top = 6.dp), fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
    Muted(note)
}

/** The name of a month at the column in which the month begins. */
private class MonthLabel(val text: TextLayoutResult, val x: Float) {
    val end: Float get() = x + text.size.width
}

/** Every second month from the first one. Very large letters need wider steps, but they stay even. */
private fun evenLabels(all: List<MonthLabel>, width: Float, gap: Float): List<MonthLabel> {
    var every = 2
    while (true) {
        val some = all.filterIndexed { i, _ -> i % every == 0 }.toMutableList()
        // A challenge that starts at the end of a month has no room for the name of that month.
        if (some.size > 1 && some[0].end + gap > some[1].x) some.removeAt(0)
        some.removeAll { it.end > width }
        if ((1 until some.size).all { some[it - 1].end + gap <= some[it].x }) return some
        every += 2
    }
}

/** Every day of the challenge as one square in the colour of its month. Stronger means a bigger amount was saved. */
@Composable
private fun YearGrid(stats: Stats) {
    val c = stats.challenge
    val offset = c.start.dayOfWeek.value - 1
    val columns = maxOf((c.length + offset + 6) / 7, 20)
    val monthColors = c.days.indices.map { c.dateAt(it).month }.distinct().associateWith { accentOf(it).color }
    val empty = colors.outlineVariant
    val now = colors.onSurface
    val missed = Accent.ORANGE.color
    val nothingYet = stats.nothingYet
    val locale = appLocale()
    val measurer = rememberTextMeasurer(16)
    val soft = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp)
    val starts = remember(c, locale) { stats.calendar.map { it.first.shortMonth(locale) to maxOf(0, c.indexOf(it.first)) } }
    val description = countResource(R.plurals.consistency_text, c.length, c.length.toString(), stats.savedIndices.size.toString())

    Canvas(Modifier.fillMaxWidth().height((18 * LocalDensity.current.fontScale).dp)) {
        val step = size.width / columns
        val labels = starts.map { (name, day) -> MonthLabel(measurer.measure(name, soft), (day + offset) / 7 * step) }
        evenLabels(labels, size.width, 6.dp.toPx()).forEach { drawText(it.text, topLeft = Offset(it.x, 0f)) }
    }
    // Its own layer: 365 squares are not drawn again when something else on the page moves.
    Canvas(Modifier.fillMaxWidth().aspectRatio(columns / 7f).graphicsLayer {}.semantics { contentDescription = description }) {
        val step = size.width / columns
        val box = Size(step * .8f, step * .8f)
        val round = CornerRadius(step * .2f)
        val line = 1.dp.toPx()
        fun ring(color: Color, place: Offset, width: Float) =
            drawRoundRect(color, place + Offset(width / 2, width / 2), Size(box.width - width, box.height - width), round, style = Stroke(width))
        c.days.forEachIndexed { i, day ->
            val place = Offset((i + offset) / 7 * step, (i + offset) % 7 * step)
            val color = monthColors.getValue(c.dateAt(i).month)
            val share = stats.shareOf(i)
            when {
                day.saved -> drawRoundRect(color, place, box, round, alpha = if (share > .66f) 1f else if (share > .33f) .8f else .6f)
                i == stats.today -> ring(now, place, line * 1.4f)
                i < stats.today -> ring(missed, place, line)
                nothingYet -> drawRoundRect(color, place, box, round, alpha = .26f)
                else -> drawRoundRect(empty, place, box, round)
            }
            // Around the dot, so that its colour stays whole.
            if (day.saved && i == stats.today) drawRoundRect(now, place - Offset(line / 2, line / 2), Size(box.width + line, box.height + line), round, style = Stroke(line))
        }
    }
}

@Composable
private fun KeptIn(state: UiState, stats: Stats) {
    val places = stats.challenge.balances().filter { it.value > 0 }.toList().sortedByDescending { it.second }
    if (places.isEmpty()) return
    TitledBox(stringResource(R.string.kept_in)) {
        Row(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            places.forEach { (place, value) -> Box(Modifier.weight(value.toFloat()).fillMaxHeight().background(accentOf(place).color)) }
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = if (isTight()) Arrangement.spacedBy(20.dp) else Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            places.forEach { (place, value) ->
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(10.dp).background(accentOf(place).color, RoundedCornerShape(3.dp)))
                        Text(placeName(place), fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    Text(state.money.text(value), fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun Entries(vm: AppViewModel, state: UiState, stats: Stats) {
    val c = stats.challenge
    if (c.entries.isEmpty()) return
    TitledBox(stringResource(R.string.entries_title)) {
        c.entries.reversed().forEachIndexed { n, entry ->
            if (n > 0) HorizontalDivider(color = colors.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text((if (entry.amountMinor > 0) "+" else "") + state.money.text(entry.amountMinor), fontWeight = FontWeight.SemiBold)
                    Muted(placeName(entry.place) + ", " + c.dateAt(entry.dayIndex).long(appLocale()))
                }
                RoundIcon(Tap.REMOVE, R.drawable.ic_delete, stringResource(R.string.remove)) { vm.panel = Panel.RemoveEntry(entry) }
            }
        }
    }
}
