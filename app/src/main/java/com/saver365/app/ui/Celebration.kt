package com.saver365.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.Stats

fun isCelebration(panel: Panel?) = panel is Panel.DaysReached || panel is Panel.GoalReached

/** Covers the whole screen, on top of the page. Always dark, in both themes. */
@Composable
fun CelebrationPage(vm: AppViewModel, panel: Panel, state: UiState, stats: Stats?) = PageTheme(dark = true) {
    val goal = panel is Panel.GoalReached
    val accent = if (goal) accentOf(state.settings.goalKind) else Accent.ORANGE
    val title = if (panel is Panel.DaysReached) countResource(R.plurals.days_reached, panel.days) else stringResource(R.string.goal_done)
    val close = { vm.panel = null }
    BackHandler(onBack = close)
    val light = accent.color
    Box(
        // Takes every touch, so that nothing below can be tapped.
        Modifier.fillMaxSize().pointerInput(Unit) {}.semantics { paneTitle = title }.background(colors.background)
            .drawBehind { glow(light.copy(alpha = .42f), Offset(size.width / 2, size.height * .36f), size.width * .9f, 340.dp.toPx()) },
        contentAlignment = Alignment.TopCenter,
    ) {
        Party(Modifier.matchParentSize())
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) { Message(vm, if (goal) filledIcon(state.settings.goalKind) else R.drawable.ic_trophy_fill, accent, title, state, stats?.saved ?: 0L) }
            PrimaryButton(Tap.SHARE, stringResource(R.string.share_it), icon = R.drawable.ic_share) { close(); vm.open(Screen.SHARE) }
            SecondaryButton(Tap.CONTINUE, stringResource(R.string.next), Modifier.padding(top = 4.dp), color = colors.onSurface, onClick = close)
        }
    }
}

@Composable
private fun Message(vm: AppViewModel, @DrawableRes icon: Int, accent: Accent, title: String, state: UiState, saved: Long) {
    val happened = justNow(vm, Moment.CELEBRATED)
    val grow = rememberGrow(happened)
    val shown by rememberRunning(if (happened) 0L else saved, saved, state.country.unitMinor)
    AppIcon(icon, Modifier.graphicsLayer { scaleX = grow.value; scaleY = grow.value; alpha = ((grow.value - .4f) * 3).coerceIn(0f, 1f) }, size = 128, tint = accent.color)
    Text(title, Modifier.padding(top = 16.dp), fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    FittedNumber(state.money.text(shown), state.money.text(saved), 56, 1.3f, color = accent.color)
    Muted(stringResource(R.string.total_saved), align = TextAlign.Center)
}

private val Paper = listOf(0xFFA9E0CD, 0xFFFFC78F, 0xFFA9D2F7, 0xFFFFB3C4, 0xFFCFC3FF, 0xFFFFFFFF).map { Color(it) }

/** Rays that turn slowly, and falling paper. Without animations the rays stand still and there is no paper. */
@Composable
private fun Party(modifier: Modifier) {
    val motion = LocalMotion.current
    val clock = rememberClock()
    Box(
        modifier.drawWithCache {
            val center = Offset(size.width / 2, size.height * .32f)
            val radius = 320.dp.toPx()
            val area = Rect(center, radius)
            val rays = Path().apply {
                repeat(15) { moveTo(center.x, center.y); arcTo(area, it * 24f - 90f, 9f, false); close() }
            }
            val fade = Brush.radialGradient(0f to Color(0x24FFFFFF), .85f to Color.Transparent, center = center, radius = radius)
            onDrawBehind { rotate(clock.value / 40_000f % 1f * 360f, center) { drawPath(rays, fade) } }
        },
    )
    if (motion) {
        Canvas(modifier) {
            val piece = Size(9.dp.toPx(), 14.dp.toPx())
            val dot = 4.5.dp.toPx()
            repeat(44) { n ->
                val time = 3200f + n * 7 % 10 * 250f
                val part = ((clock.value + n * 13 % 40 * 100f) / time) % 1f
                val x = size.width * (n * 61 % 100) / 100f + (n * 29 % 80 - 40).dp.toPx() * part
                val y = -24.dp.toPx() + (size.height + 48.dp.toPx()) * part
                val color = Paper[n % Paper.size]
                if (n % 3 == 2) drawCircle(color, dot, Offset(x, y))
                else rotate(720f * part, Offset(x, y)) {
                    drawRoundRect(color, Offset(x - piece.width / 2, y - piece.height / 2), piece, CornerRadius(2.dp.toPx()))
                }
            }
        }
    }
}
