package com.saver365.app.ui

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.saver365.app.logic.Money

private const val TURN_MS = 340
private const val TICK_MS = 300
private const val COUNT_MS = 500
private const val FILL_MS = 600

/** False when "Remove animations" is on in the phone settings. Everything then shows its final state at once. */
val LocalMotion = staticCompositionLocalOf { true }

private fun Context.motionAllowed() = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

/** Looks again whenever the app comes to the front. */
@Composable
fun motionAllowed(): Boolean {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.motionAllowed()) }
    LifecycleResumeEffect(Unit) {
        allowed = context.motionAllowed()
        onPauseOrDispose {}
    }
    return allowed
}

/**
 * Something that just happened and may be animated once. The view model keeps it until a screen takes it,
 * so coming back to a page or changing the language never plays an animation again.
 */
enum class Moment { PAGE_OPENED, DAY_OPENED, DAY_SAVED }

/** Runs from 0 to 1 when the [moment] has just happened, and is 1 from the start otherwise. */
@Composable
private fun rememberOnce(vm: AppViewModel, moment: Moment, millis: Int): State<Float> {
    val motion = LocalMotion.current
    val part = remember { Animatable(if (vm.take(moment) && motion) 0f else 1f) }
    LaunchedEffect(Unit) { if (part.value < 1f) part.animateTo(1f, tween(millis)) }
    return part.asState()
}

/** How far the ring or the chart of a page is filled. */
@Composable
fun rememberFill(vm: AppViewModel): State<Float> = rememberOnce(vm, Moment.PAGE_OPENED, FILL_MS)

/** Follows [target], for a value that changes while its page is open. */
@Composable
fun rememberFollowing(target: Float): State<Float> {
    val motion = LocalMotion.current
    val value = remember { Animatable(target) }
    LaunchedEffect(target) { if (motion) value.animateTo(target, tween(FILL_MS)) else value.snapTo(target) }
    return value.asState()
}

/** Shows [page], and when the day was just opened, turns the [cover] up and away from it like a calendar page. */
@Composable
fun PageTurn(vm: AppViewModel, cover: @Composable () -> Unit, page: @Composable () -> Unit) {
    val turn = rememberOnce(vm, Moment.DAY_OPENED, TURN_MS)
    val covered by remember { derivedStateOf { turn.value < 1f } }
    Box {
        page()
        if (covered) {
            Box(
                Modifier.matchParentSize().clearAndSetSemantics {}.graphicsLayer {
                    transformOrigin = TransformOrigin(.5f, 0f)
                    cameraDistance = 14f
                    rotationX = 90f * turn.value
                },
                propagateMinConstraints = true,
            ) { cover() }
        }
    }
}

/** A round tick that draws itself when today was just saved. */
@Composable
fun SavedTick(vm: AppViewModel) {
    val part = rememberOnce(vm, Moment.DAY_SAVED, TICK_MS)
    val back = colors.primary
    val front = colors.onPrimary
    val tick = remember { Path() }
    val drawn = remember { Path() }
    val measure = remember { PathMeasure() }
    Canvas(Modifier.size(24.dp)) {
        val p = part.value
        drawCircle(back, size.minDimension / 2 * (.5f + .5f * p))
        tick.rewind()
        tick.moveTo(size.width * .29f, size.height * .52f)
        tick.lineTo(size.width * .44f, size.height * .67f)
        tick.lineTo(size.width * .72f, size.height * .36f)
        drawn.rewind()
        measure.setPath(tick, false)
        measure.getSegment(0f, measure.length * p, drawn, true)
        drawPath(drawn, front, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** The total. It counts up after a saving, and shows a smaller amount at once. */
@Composable
fun CountedTotal(amount: Long, money: Money) {
    val motion = LocalMotion.current
    var from by remember { mutableLongStateOf(amount) }
    var to by remember { mutableLongStateOf(amount) }
    val part = remember { Animatable(1f) }
    LaunchedEffect(amount) {
        if (amount == to) return@LaunchedEffect
        from = if (motion && amount > to) to else amount
        to = amount
        if (from != to) {
            part.snapTo(0f)
            part.animateTo(1f, tween(COUNT_MS))
        }
    }
    val shown = when {
        !motion -> amount
        part.value >= 1f -> to
        else -> {
            // Whole units on the way, so no paise flicker past.
            val now = from + (to - from) * (part.value * 1000).toInt() / 1000
            now - now % money.country.unitMinor
        }
    }
    Text(money.text(shown), fontSize = 24.sp, fontWeight = FontWeight.Bold)
}

enum class Buzz { SAVED, CELEBRATION }

/** Goes through Android's touch feedback, which needs no permission and follows the phone's own setting. */
fun HapticFeedback.play(buzz: Buzz) = performHapticFeedback(
    when (buzz) {
        Buzz.SAVED -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackType.Confirm else HapticFeedbackType.ContextClick
        Buzz.CELEBRATION -> HapticFeedbackType.LongPress
    },
)
