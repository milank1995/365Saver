package com.saver365.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.logic.Growth
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a reading stays after the finger is gone. */
private const val STAY_MS = 1400L

/** The point of a chart that is being read, or null when it shows today. */
class Finger {
    var at by mutableStateOf<Int?>(null)
        private set
    private var back: Job? = null

    fun read(point: Int) {
        back?.cancel()
        at = point
    }

    fun leave(scope: CoroutineScope) {
        back?.cancel()
        back = scope.launch { delay(STAY_MS); at = null }
    }
}

/** Slide sideways or tap to read a point. Moving up and down still scrolls the page. */
@Composable
private fun Modifier.readable(vm: AppViewModel, finger: Finger, values: List<Long>, rest: Int, text: (Long) -> String, pointAt: (Float) -> Int): Modifier {
    val scope = rememberCoroutineScope()
    val last = values.size - 1
    val label = stringResource(R.string.progress)
    return semantics {
        val at = finger.at ?: rest
        contentDescription = label
        stateDescription = text(values[at.coerceIn(0, last)])
        progressBarRangeInfo = ProgressBarRangeInfo(at.toFloat(), 0f..last.toFloat().coerceAtLeast(1f), maxOf(0, minOf(last, 60) - 1))
        setProgress { finger.read(it.roundToInt().coerceIn(0, last)); finger.leave(scope); true }
    }.pointerInput(finger, values) {
        fun read(x: Float) = finger.read(pointAt((x / size.width).coerceIn(0f, 1f)).coerceIn(0, last))
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slide = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            if (slide != null) {
                read(slide.position.x)
                horizontalDrag(slide.id) { it.consume(); read(it.position.x) }
            } else if (currentEvent.changes.all { !it.pressed && !it.isConsumed }) {
                read(down.position.x)
            } else {
                return@awaitEachGesture
            }
            vm.chartUsed = true
            finger.leave(scope)
        }
    }
}

@Composable
private fun chartHeight(): Dp = if (isTall()) 164.dp else 132.dp

/**
 * The line and the dot are two layers: while a finger slides, or the ring around the dot moves, only the dot is drawn again.
 * [hollowEnd] marks the end of the year while nothing is saved.
 */
@Composable
fun GrowthChart(vm: AppViewModel, growth: Growth, finger: Finger, text: (Long) -> String, hollowEnd: Boolean = false) {
    val values = growth.values
    val last = maxOf(1, values.size - 1)
    val high = maxOf(1L, values.max()) * 1.02f
    val fill = rememberFill(vm)
    val pulse = rememberPulse()
    val color = colors.primary
    val white = colors.onSurface
    val axis = colors.outlineVariant

    // The dot of today needs a little room above the line and below it.
    fun place(point: Int, size: Size, pad: Float) =
        Offset(size.width * point / last, size.height - pad - (size.height - 3 * pad) * (values[point] / high))

    Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(chartHeight()).readable(vm, finger, values, growth.now, text) { (it * last).roundToInt() }) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {}.drawWithCache {
                val pad = 4.dp.toPx()
                val base = size.height - pad
                fun line(from: Int, to: Int) = Path().apply {
                    for (i in from..to) place(i, size, pad).let { if (i == from) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
                }
                val end = if (hollowEnd) values.size - 1 else growth.now
                val done = line(0, growth.now)
                val coming = if (growth.now < values.size - 1) line(growth.now, values.size - 1) else null
                val area = Path().apply {
                    addPath(line(0, end))
                    lineTo(place(end, size, pad).x, base)
                    lineTo(0f, base)
                    close()
                }
                val strength = if (hollowEnd) .21f else .42f
                val light = Brush.verticalGradient(listOf(color.copy(alpha = strength), color.copy(alpha = 0f)), 0f, base)
                val solid = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val dots = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx())))
                onDrawBehind {
                    drawLine(axis, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
                    // Opens from left to right. A little wider than the card, so that round ends are not cut off.
                    clipRect(left = -pad, top = -pad, right = (size.width + pad) * fill.value, bottom = size.height + pad) {
                        drawPath(area, light)
                        if (coming != null) drawPath(coming, color, style = dots)
                        drawPath(done, color, style = solid)
                    }
                }
            },
        )
        Canvas(Modifier.fillMaxSize().graphicsLayer {}) {
            val pad = 4.dp.toPx()
            val at = finger.at?.coerceIn(0, values.size - 1)
            if (fill.value < 1f) return@Canvas
            if (hollowEnd) {
                val end = place(values.size - 1, size, pad)
                drawCircle(CardWell, 6.dp.toPx(), end)
                drawCircle(color, 7.dp.toPx(), end, style = Stroke(2.5.dp.toPx()))
            }
            val center = place(at ?: growth.now, size, pad)
            if (at == null) drawCircle(white, 11.dp.toPx() * (.5f + 1.4f * pulse.value), center, alpha = .5f * (1f - pulse.value))
            else drawFingerLine(center.x, white)
            drawCircle(white, 6.dp.toPx(), center)
        }
    }
}

private fun DrawScope.drawFingerLine(x: Float, color: Color) {
    val dash = 4.dp.toPx()
    drawLine(color.copy(alpha = .5f), Offset(x, 0f), Offset(x, size.height * .97f), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
}

/** One bar for each month until today, in the colour of the month. The one being read stands out. */
@Composable
fun MonthBars(vm: AppViewModel, months: List<LocalDate>, values: List<Long>, finger: Finger, text: (Long) -> String) {
    val locale = appLocale()
    val measurer = rememberTextMeasurer(16)
    val soft = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp)
    val barColors = months.map { accentOf(it.month).color }
    val fill = rememberFill(vm)
    val slots = maxOf(months.size, 4)
    val crowded = months.size > 6
    val labels = remember(months, locale) {
        months.map { if (!crowded) it.shortMonth(locale) else if (locale.language == "hi") it.monthValue.toString() else it.monthName(locale).take(1) }
    }
    val high = maxOf(1L, values.max()).toFloat()

    Canvas(Modifier.fillMaxWidth().padding(top = 12.dp).height(chartHeight()).graphicsLayer {}.readable(vm, finger, values, values.size - 1, text) { (it * slots).toInt() }) {
        val slot = size.width / slots
        val width = minOf(44.dp.toPx(), slot - 8.dp.toPx())
        val widest = labels.maxOf { measurer.measure(it, soft).size.width }
        val fitting = if (widest > slot * .9f) soft.copy(fontSize = soft.fontSize * (slot * .9f / widest)) else soft
        val base = size.height - measurer.measure(labels[0], fitting).size.height - 6.dp.toPx()
        val at = finger.at
        values.forEachIndexed { i, value ->
            val center = slot * i + slot / 2
            val tall = base * maxOf(.03f, value / high) * fill.value
            drawRoundRect(barColors[i], Offset(center - width / 2, base - tall), Size(width, tall), CornerRadius(8.dp.toPx()), alpha = if (at == null || at == i) 1f else .35f)
            val label = measurer.measure(labels[i], fitting)
            drawText(label, topLeft = Offset(center - label.size.width / 2f, base + 6.dp.toPx()))
        }
    }
}
