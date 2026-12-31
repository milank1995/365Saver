package com.saver365.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.logic.Money
import com.saver365.app.logic.Stats
import java.time.YearMonth

private enum class ChartView(val label: Int) { SO_FAR(R.string.chart_so_far), YEAR(R.string.chart_year), MONTHS(R.string.chart_months) }

@Composable
fun ProgressScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val money = state.money
    val c = stats.challenge
    val locale = appLocale()
    val fill = rememberFill(vm)
    var view by rememberSaveable { mutableStateOf(ChartView.SO_FAR) }

    Muted(stringResource(R.string.total_saved))
    Text(money.text(stats.saved), fontSize = 38.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold)
    if (stats.today >= c.length || c.days.last().saved) {
        Muted(stringResource(R.string.challenge_over) + ", " + stringResource(R.string.consistency_text, c.length.toString(), stats.savedIndices.size.toString()))
    } else if (stats.daysSoFar > 0) Muted(stringResource(R.string.estimate, c.end.long(locale), money.text(stats.estimate)))

    Segments(ChartView.entries, view, Modifier.padding(vertical = 14.dp), label = { stringResource(it.label) }) { view = it }
    if (view == ChartView.MONTHS) MonthBars(stats, money, fill) else GrowthChart(stats, money, fill, wholeYear = view == ChartView.YEAR)

    ButtonPair(
        Modifier.padding(top = 12.dp, bottom = 16.dp),
        first = { SecondaryButton(stringResource(R.string.extra_saving), it, icon = R.drawable.ic_add) { vm.panel = Panel.AddEntry(false) } },
        second = { SecondaryButton(stringResource(R.string.withdrawal), it, enabled = stats.saved > 0, icon = R.drawable.ic_remove) { vm.panel = Panel.AddEntry(true) } },
    )

    HorizontalDivider(color = colors.outlineVariant)
    StatRow(
        { Stat("${stats.consistency}%", stringResource(R.string.consistency), stringResource(R.string.consistency_text, stats.daysSoFar.toString(), stats.savedIndices.size.toString()), R.drawable.ic_check, Accent.GREEN, it) },
        { Stat(countResource(R.plurals.days_count, stats.streak), stringResource(R.string.streak), countResource(R.plurals.streak_best, stats.bestStreak), R.drawable.ic_fire, Accent.ORANGE, it) },
    )
    StatRow(
        {
            val big = stats.biggestIndex
            Stat(money.text(if (big == null) 0 else c.amountAt(big)), stringResource(R.string.biggest_saved), if (big == null) "" else c.dateAt(big).long(locale), R.drawable.ic_trophy, Accent.VIOLET, it)
        },
        { Stat(money.text(stats.average), stringResource(R.string.daily_average), stringResource(R.string.on_saved_days), R.drawable.ic_chart, Accent.BLUE, it) },
    )

    SectionTitle(stringResource(R.string.your_days, c.length.toString()))
    YearGrid(stats)

    val places = c.balances().filter { it.value > 0 }.toList().sortedByDescending { it.second }
    if (places.isNotEmpty()) {
        SectionTitle(stringResource(R.string.kept_in))
        Row(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            places.forEach { (place, value) -> Box(Modifier.weight(value.toFloat()).fillMaxHeight().background(accentOf(place).color)) }
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = if (isTight()) Arrangement.spacedBy(20.dp) else Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            places.forEach { (place, value) ->
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(10.dp).background(accentOf(place).color, RoundedCornerShape(3.dp)))
                        Text(placeName(place), fontSize = 14.sp)
                    }
                    Text(money.text(value), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (c.entries.isNotEmpty()) {
        SectionTitle(stringResource(R.string.entries_title))
        c.entries.reversed().forEach { entry ->
            HorizontalDivider(color = colors.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text((if (entry.amountMinor > 0) "+" else "") + money.text(entry.amountMinor), fontWeight = FontWeight.SemiBold)
                    Muted(placeName(entry.place) + ", " + c.dateAt(entry.dayIndex).long(locale))
                }
                RoundIcon(R.drawable.ic_delete, stringResource(R.string.remove)) { vm.panel = Panel.RemoveEntry(entry) }
            }
        }
    }

    SecondaryButton(stringResource(R.string.share_progress), Modifier.padding(top = 24.dp), icon = R.drawable.ic_share) { vm.open(Screen.SHARE) }
}

@Composable
private fun StatRow(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    if (isTight()) {
        left(Modifier.fillMaxWidth().padding(vertical = 12.dp))
        HorizontalDivider(color = colors.outlineVariant)
        right(Modifier.fillMaxWidth().padding(vertical = 12.dp))
        HorizontalDivider(color = colors.outlineVariant)
        return
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        left(Modifier.weight(1f).padding(vertical = 12.dp))
        VerticalDivider(Modifier.fillMaxHeight(), color = colors.outlineVariant)
        right(Modifier.weight(1f).padding(vertical = 12.dp).padding(start = 16.dp))
    }
    HorizontalDivider(color = colors.outlineVariant)
}

@Composable
private fun Stat(value: String, label: String, note: String, icon: Int, accent: Accent, modifier: Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppIcon(icon, size = 18, tint = accent.color)
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = accent.color)
        }
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Muted(note)
    }
}

/** Savings so far as a filled line; the year view adds the estimate as a dashed line. */
@Composable
private fun GrowthChart(stats: Stats, money: Money, filled: State<Float>, wholeYear: Boolean) {
    val c = stats.challenge
    val locale = appLocale()
    val measurer = rememberTextMeasurer()
    val line = colors.primary
    val axis = colors.outlineVariant
    val strong = TextStyle(color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    val soft = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp)
    val points = stats.cumulative.ifEmpty { listOf(0L) }
    val lastIndex = if (wholeYear) c.length - 1 else maxOf(1, points.size - 1)
    val from = c.start.dayMonth(locale)
    val to = c.dateAt(lastIndex).dayMonth(locale)
    val now = money.text(points.last())
    val estimate = money.text(stats.estimate)
    val description = stringResource(R.string.total_saved) + " " + now

    Canvas(Modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = description }) {
        val base = size.height - maxOf(24.dp.toPx(), measurer.measure("0", soft).size.height + 6.dp.toPx())
        val top = maxOf(28.dp.toPx(), measurer.measure("0", strong).size.height + 9.dp.toPx())
        val high = maxOf(1L, points.max(), if (wholeYear) stats.estimate else 0L).toFloat()
        fun x(i: Int) = size.width * i / lastIndex.coerceAtLeast(1)
        fun y(v: Long) = base - (base - top) * (v / high)

        drawLine(axis, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        val path = Path()
        points.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v)) }
        val endX = x(points.size - 1)
        val endY = y(points.last())
        val guess = wholeYear && points.size < c.length && stats.daysSoFar > 0
        // The chart fills from left to right when the page opens. The amounts appear at the end, so they are never cut.
        clipRect(right = size.width * filled.value) {
            val fill = Path().apply { addPath(path); lineTo(endX, base); lineTo(0f, base); close() }
            drawPath(fill, Brush.verticalGradient(listOf(line.copy(alpha = .28f), line.copy(alpha = .02f)), startY = top, endY = base))
            drawPath(path, line, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
            if (guess) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))
                drawLine(line, Offset(endX, endY), Offset(size.width, y(stats.estimate)), 2.dp.toPx(), pathEffect = dash)
            }
            drawCircle(line, 4.5.dp.toPx(), Offset(endX.coerceIn(5.dp.toPx(), size.width - 5.dp.toPx()), endY))
        }
        val textAlpha = ((filled.value - .7f) / .3f).coerceIn(0f, 1f)
        if (guess) {
            val label = measurer.measure(estimate, strong)
            drawText(label, topLeft = Offset(size.width - label.size.width, y(stats.estimate) - label.size.height - 4.dp.toPx()), alpha = textAlpha)
        }
        val nowText = measurer.measure(now, strong)
        if (!wholeYear) {
            drawText(nowText, topLeft = Offset(size.width - nowText.size.width, endY - nowText.size.height - 8.dp.toPx()), alpha = textAlpha)
        } else if (endX < size.width * .55f) {
            drawText(nowText, topLeft = Offset((endX - 4.dp.toPx()).coerceAtLeast(0f), (endY - nowText.size.height - 20.dp.toPx()).coerceAtLeast(0f)), alpha = textAlpha)
        }
        drawText(measurer.measure(from, soft), topLeft = Offset(0f, base + 5.dp.toPx()))
        val end = measurer.measure(to, soft)
        drawText(end, topLeft = Offset(size.width - end.size.width, base + 5.dp.toPx()))
    }
}

@Composable
private fun MonthBars(stats: Stats, money: Money, filled: State<Float>) {
    val locale = appLocale()
    val measurer = rememberTextMeasurer()
    val bar = colors.primary
    val axis = colors.outlineVariant
    val strong = TextStyle(color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    val soft = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp)
    val months = stats.months
    val crowded = months.size > 7
    val labels = months.map { (key, _) ->
        if (crowded) (key % 100).toString() else YearMonth.of(key / 100, key % 100).atDay(1).shortMonth(locale)
    }
    val description = months.mapIndexed { i, m -> labels[i] + " " + money.text(m.second) }.joinToString(", ")

    Canvas(Modifier.fillMaxWidth().height(180.dp).semantics { contentDescription = description }) {
        val base = size.height - maxOf(24.dp.toPx(), measurer.measure("0", soft).size.height + 6.dp.toPx())
        val top = maxOf(28.dp.toPx(), measurer.measure("0", strong).size.height + 9.dp.toPx())
        drawLine(axis, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        val high = maxOf(1L, months.maxOfOrNull { it.second } ?: 0L).toFloat()
        val slot = size.width / maxOf(months.size, 4)
        val width = minOf(40.dp.toPx(), slot * .72f)
        val amountsFit = !crowded && months.all { measurer.measure(money.number(it.second), strong).size.width <= slot }
        // With a big font the names of the months must not touch each other.
        val widest = labels.maxOf { measurer.measure(it, soft).size.width }
        val small = if (widest > slot * .85f) soft.copy(fontSize = soft.fontSize * (slot * .85f / widest)) else soft
        months.forEachIndexed { i, (_, value) ->
            val h = (base - top) * (value / high) * filled.value
            val center = slot * i + slot / 2
            drawRoundRect(bar, Offset(center - width / 2, base - h), Size(width, h), CornerRadius(4.dp.toPx()))
            if (amountsFit) {
                val text = measurer.measure(money.number(value), strong)
                drawText(text, topLeft = Offset(center - text.size.width / 2f, base - h - text.size.height - 4.dp.toPx()))
            }
            val label = measurer.measure(labels[i], small)
            drawText(label, topLeft = Offset(center - label.size.width / 2f, base + 5.dp.toPx()))
        }
    }
}

/** Every day as one square. Darker means a bigger amount was saved. */
@Composable
private fun YearGrid(stats: Stats) {
    val c = stats.challenge
    val offset = c.start.dayOfWeek.value - 1
    val columns = (c.length + offset + 6) / 7
    val biggest = c.days.indices.maxOf { c.amountAt(it) }
    val saved = colors.primary
    val empty = colors.outlineVariant
    val missed = colors.outline
    val description = stringResource(R.string.consistency_text, c.length.toString(), stats.savedIndices.size.toString())

    Canvas(Modifier.fillMaxWidth().aspectRatio(maxOf(columns, 20) / 7f).semantics { contentDescription = description }) {
        val step = size.width / maxOf(columns, 20)
        val box = step * .8f
        val round = CornerRadius(step * .16f)
        c.days.forEachIndexed { i, day ->
            val place = Offset((i + offset) / 7 * step, (i + offset) % 7 * step)
            val share = c.amountAt(i).toFloat() / biggest
            when {
                day.saved -> drawRoundRect(saved, place, Size(box, box), round, alpha = if (share > .66f) 1f else if (share > .33f) .68f else .42f)
                i < stats.today -> drawRoundRect(missed, place, Size(box, box), round, style = Stroke(1f))
                else -> drawRoundRect(empty, place, Size(box, box), round)
            }
        }
    }
}
