package com.saver365.app.ui

import androidx.compose.runtime.produceState
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/** Changing a page, its colour or the open tab. */
const val PAGE_MS = 300
private const val NUMBER_MS = 900
private const val FILL_MS = 600
const val POP_MS = 800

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
enum class Moment { PAGE_OPENED, DAY_OPENED, DAY_SAVED, CELEBRATED }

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

/**
 * A number on its way from [from] to [to], fast first and slow at the end. Whole units only, so no paise flicker past.
 * Later changes of [to] show at once.
 */
@Composable
fun rememberRunning(from: Long, to: Long, unitMinor: Long): State<Long> {
    val motion = LocalMotion.current
    val part = remember { Animatable(if (motion && from != to) 0f else 1f) }
    val target by rememberUpdatedState(to)
    LaunchedEffect(Unit) { if (part.value < 1f) part.animateTo(1f, tween(NUMBER_MS, easing = { 1 - (1 - it) * (1 - it) * (1 - it) })) }
    return remember {
        derivedStateOf {
            if (part.value >= 1f) target
            else (from + ((target - from) * part.value.toDouble()).toLong()).let { it - it % unitMinor }
        }
    }
}

/** A number that runs from what is on screen to [target] whenever the target changes. */
@Composable
fun rememberFollowingNumber(target: Long, unitMinor: Long): State<Long> {
    val motion = LocalMotion.current
    val shown = remember { mutableLongStateOf(target) }
    LaunchedEffect(target, motion) {
        val from = shown.longValue
        if (motion && from != target) {
            animate(0f, 1f, animationSpec = tween(NUMBER_MS, easing = { 1 - (1 - it) * (1 - it) * (1 - it) })) { part, _ ->
                shown.longValue = (from + ((target - from) * part.toDouble()).toLong()).let { it - it % unitMinor }
            }
        }
        shown.longValue = target
    }
    return shown
}

/** From 0 to 1 once, or 1 from the start when nothing [happened] just now. */
@Composable
fun rememberOnce(happened: Boolean, spec: AnimationSpec<Float>): State<Float> {
    val part = remember { Animatable(if (happened) 0f else 1f) }
    LaunchedEffect(Unit) { if (part.value < 1f) part.animateTo(1f, spec) }
    return part.asState()
}

/** True once, when the [moment] has just happened and the phone allows animations. */
@Composable
fun justNow(vm: AppViewModel, moment: Moment): Boolean {
    val motion = LocalMotion.current
    return remember { vm.take(moment) && motion }
}

/** Glides between the smallest and the biggest amount while the day is closed. Stops when it is not on screen. */
@Composable
fun rememberSweep(): State<Float> =
    if (!LocalMotion.current) remember { mutableFloatStateOf(.5f) }
    else rememberInfiniteTransition(label = "sweep").animateFloat(
        .03f, .97f, infiniteRepeatable(tween(2600, easing = CubicBezierEasing(.42f, 0f, .58f, 1f)), RepeatMode.Reverse), label = "sweep",
    )

/** The dot runs once across the line and stops at [at]. When the amount changes later, it glides there. */
@Composable
fun rememberSettle(at: Float, happened: Boolean): State<Float> {
    val motion = LocalMotion.current
    val place = remember { Animatable(if (happened) .03f else at) }
    LaunchedEffect(at) {
        when {
            place.value == at -> Unit
            !motion -> place.snapTo(at)
            happened && place.value == .03f -> {
                place.animateTo(.97f, tween(340, easing = EaseOut))
                place.animateTo(at, tween(410, easing = EaseOut))
            }
            else -> place.animateTo(at, tween(PAGE_MS, easing = EaseOut))
        }
    }
    return place.asState()
}

/**
 * From 0 to 1 when the page was opened, and again whenever [shown] changes while it is open.
 * The days of a month come up one after the other with it.
 */
@Composable
fun rememberPop(vm: AppViewModel, shown: Any): State<Float> {
    val motion by rememberUpdatedState(LocalMotion.current)
    val opened = justNow(vm, Moment.PAGE_OPENED)
    val first = remember { shown }
    var changed by remember { mutableStateOf(false) }
    val part = remember(shown) {
        if (shown != first) changed = true
        Animatable(if (motion && (opened || changed)) 0f else 1f)
    }
    LaunchedEffect(part) { if (part.value < 1f) part.animateTo(1f, tween(POP_MS, easing = LinearEasing)) }
    return part.asState()
}

/** Again and again from 0 to 1, for the ring around the dot of today. Read it only while drawing. */
@Composable
fun rememberPulse(): State<Float> =
    if (!LocalMotion.current) remember { mutableFloatStateOf(.4f) }
    else rememberInfiniteTransition(label = "pulse").animateFloat(0f, 1f, infiniteRepeatable(tween(2000, easing = EaseOut)), label = "pulse")

/** Milliseconds since the celebration came up. Runs only while it is on screen; read it only while drawing. */
@Composable
fun rememberClock(): State<Long> {
    val motion = LocalMotion.current
    return produceState(0L, motion) {
        if (!motion) return@produceState
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { value = it - start }
    }
}

/** The big icon jumps up and goes a little too far before it stands still. */
@Composable
fun rememberGrow(happened: Boolean): State<Float> {
    val size = remember { Animatable(if (happened) .4f else 1f) }
    LaunchedEffect(Unit) { if (size.value < 1f) size.animateTo(1f, tween(800, easing = CubicBezierEasing(.2f, 1.8f, .4f, 1f))) }
    return size.asState()
}

enum class Buzz { SAVED, CELEBRATION }

/** Goes through Android's touch feedback, which needs no permission and follows the phone's own setting. */
fun HapticFeedback.play(buzz: Buzz) = performHapticFeedback(
    when (buzz) {
        Buzz.SAVED -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackType.Confirm else HapticFeedbackType.ContextClick
        Buzz.CELEBRATION -> HapticFeedbackType.LongPress
    },
)
