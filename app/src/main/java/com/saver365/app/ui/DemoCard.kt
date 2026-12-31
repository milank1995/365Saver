package com.saver365.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.saver365.app.R
import com.saver365.app.data.GoalKind
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Engine
import kotlinx.coroutines.delay

private val DemoDays = listOf(73, 2, 365, 221)
private val DemoGoals = listOf(
    GoalKind.PHONE to R.drawable.ic_goal_phone_fill, GoalKind.TRIP to R.drawable.ic_flight_fill, GoalKind.BIKE to R.drawable.ic_bike_fill,
    GoalKind.HOME to R.drawable.ic_home_fill, GoalKind.STUDY to R.drawable.ic_school_fill, GoalKind.WEDDING to R.drawable.ic_wedding_fill,
)

private enum class DemoStep { OPENED, SAVED, YEAR, DONE }

private const val YEAR_MS = 2200

/** Plays the whole app in 13 seconds: four days are opened and saved, then the year runs to its end. Made-up days, nothing is stored. */
private class Demo {
    var index by mutableIntStateOf(0)
    var step by mutableStateOf(DemoStep.SAVED)
    val flip = Animatable(1f)
    val part = Animatable(1f)

    suspend fun play() {
        while (true) {
            while (index < DemoDays.size) {
                step = DemoStep.OPENED
                part.snapTo(0f)
                flip.snapTo(0f)
                flip.animateTo(1f, tween(420))
                delay(780)
                step = DemoStep.SAVED
                part.animateTo(1f, tween(900, easing = { 1 - (1 - it) * (1 - it) * (1 - it) }))
                delay(400)
                index++
            }
            part.snapTo(0f)
            step = DemoStep.YEAR
            part.animateTo(1f, tween(YEAR_MS, easing = { 1 - (1 - it) * (1 - it) }))
            flip.snapTo(0f)
            step = DemoStep.DONE
            flip.animateTo(1f, tween(1100, easing = LinearEasing))
            delay(2500)
            index = 0
        }
    }
}

/** The card on the first page. It stops while the app is not on screen, and stands still without animations. */
@Composable
fun DemoCard(state: UiState, modifier: Modifier = Modifier) {
    val motion = LocalMotion.current
    val owner = LocalLifecycleOwner.current
    val demo = remember(motion) { Demo() }
    LaunchedEffect(demo, owner) {
        if (motion) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (demo.index >= DemoDays.size) demo.index = 0
            demo.play()
        }
    }

    val money = state.money
    val locale = appLocale()
    val whole = remember { Challenge.figures((1..BASE_MAX).toList(), BASE_MAX, 1).total }
    val before = DemoDays.take(demo.index).sum()
    val running = demo.step == DemoStep.YEAR || demo.step == DemoStep.DONE
    val number = DemoDays[demo.index.coerceAtMost(DemoDays.lastIndex)]
    // About 30 steps in a second are enough for a number, and a cheap phone has less to draw.
    val part by remember(demo) { derivedStateOf { if (demo.part.value >= 1f) 1f else (demo.part.value * 60).toInt() / 60f } }
    val day = (4 + 361 * part).toInt()
    val date = Engine.dateOf(if (running) day else number, BASE_MAX)
    val total = if (running) DemoDays.sum() + ((whole - DemoDays.sum()) * part.toDouble()).toLong() else before + (number * (if (demo.step == DemoStep.SAVED) part else 0f)).toLong()
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)

    GlassCard(modifier.clearAndSetSemantics {}, leaves = true) {
        Row(Modifier.fillMaxWidth().height((32 * scale).dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val accent = accentOf(date.month).color
            val done = demo.step == DemoStep.DONE
            AppIcon(if (done) R.drawable.ic_check_circle else R.drawable.ic_calendar, size = 20, tint = accent)
            FitText(
                when (demo.step) {
                    DemoStep.DONE -> stringResource(R.string.after_a_year)
                    DemoStep.YEAR -> date.monthName(locale)
                    else -> "${date.dayOfMonth} ${date.monthName(locale)}"
                },
                15, accent, FontWeight.SemiBold, Modifier.weight(1f), maxScale = 1.6f,
            )
            val saved = demo.step == DemoStep.SAVED
            val on = saved || done
            Row(
                Modifier.background(if (on) Accent.GREEN.color else colors.surfaceVariant, CircleShape).heightIn(min = 28.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (saved) AppIcon(R.drawable.ic_check, size = 16, tint = Night)
                FitText(
                    if (saved) stringResource(R.string.status_saved) else stringResource(R.string.day_short, (if (running) day else demo.index + 1).toString()),
                    13, if (on) Night else Color.White, FontWeight.SemiBold, maxScale = 1.4f,
                )
            }
        }
        // The size is made for the last number of the year, so it stays the same while the number runs.
        val widest = if (running) money.units(whole) else money.units(number.toLong())
        FittedNumber(
            if (running) money.units(total) else widest, widest, if (widest.length > 8) 42 else 60, 1.2f,
            Modifier.fillMaxWidth().padding(top = 10.dp).height((68 * scale.coerceAtMost(1.2f)).dp).graphicsLayer {
                if (demo.step == DemoStep.OPENED) {
                    rotationX = 80f * (1f - demo.flip.value)
                    alpha = demo.flip.value
                    cameraDistance = 14f
                }
            },
        )
        FitText(
            if (running) stringResource(R.string.total_saved) else stringResource(R.string.day_of_year, number.toString()),
            15, colors.onSurfaceVariant, FontWeight.Normal, Modifier.height((26 * scale).dp), maxScale = 1.6f,
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp).height((32 * scale).dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (demo.step == DemoStep.DONE) Arrangement.SpaceBetween else Arrangement.spacedBy(6.dp),
        ) {
            when (demo.step) {
                DemoStep.YEAR -> Unit
                DemoStep.DONE -> DemoGoals.forEachIndexed { i, (goal, icon) ->
                    AppIcon(
                        icon, size = 28, tint = accentOf(goal).color,
                        modifier = Modifier.graphicsLayer {
                            val grow = ((demo.flip.value * 1100 - i * 120) / 400).coerceIn(0f, 1f)
                            alpha = grow
                            scaleX = .4f + .6f * grow
                            scaleY = scaleX
                        },
                    )
                }
                else -> {
                    AppIcon(R.drawable.ic_savings, size = 18, tint = colors.onSurfaceVariant)
                    FitText(stringResource(R.string.total_saved), 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f), maxScale = 1.6f)
                    FitText(money.units(total), 20, Accent.GREEN.color, FontWeight.Bold, maxScale = 1.4f)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val green = Accent.GREEN.color
        val track = colors.outlineVariant
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            val round = CornerRadius(size.height / 2)
            drawRoundRect(track, cornerRadius = round)
            drawRoundRect(green, size = Size(maxOf(size.height, size.width * total / whole), size.height), cornerRadius = round)
        }
    }
}
