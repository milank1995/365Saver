package com.saver365.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** A soft oval light that fades to nothing. A plain gradient, so it costs a cheap phone nothing. */
fun DrawScope.glow(color: Color, center: Offset, radiusX: Float, radiusY: Float) = withTransform({
    translate(center.x, center.y)
    scale(radiusX / 100f, radiusY / 100f, Offset.Zero)
}) {
    drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), Offset.Zero, 100f), 100f, Offset.Zero)
}

/** The two lights of a page. They are read only while drawing, so a change of colour lays out nothing again. */
private class Glow(val first: State<Color>, val second: State<Color>)

private val LocalGlow = staticCompositionLocalOf<Glow?> { null }

/** A page with lights in the colour of [accent]. Its background and, on a pale page, its main card show them. */
@Composable
fun PageWithGlow(accent: Accent, content: @Composable () -> Unit) {
    val change = if (LocalMotion.current) tween<Color>(PAGE_MS) else snap()
    val first = animateColorAsState(accent.glow, change, label = "glow")
    val second = animateColorAsState(if (accent == Accent.GREEN) Accent.TEAL.glow else SecondGlow, change, label = "second glow")
    CompositionLocalProvider(LocalGlow provides remember { Glow(first, second) }) { PageTheme(content = content) }
}

/** Behind every page: the colour of the page with its two lights. */
@Composable
fun PageBackground(modifier: Modifier = Modifier) {
    val light = LocalGlow.current ?: return
    val look = palette
    Box(
        modifier.background(colors.background).drawBehind {
            glow(light.second.value.copy(alpha = look.secondGlow), Offset(size.width, 250.dp.toPx()), size.width * .6f, 200.dp.toPx())
            glow(light.first.value.copy(alpha = look.firstGlow), Offset(size.width * .08f, 40.dp.toPx()), size.width * .7f, 210.dp.toPx())
        },
    )
}

/** The outside edge below a card on which two more cards seem to lie. */
val LEAVES: Dp = 17.dp

/** The look of glass without any blur. Everything is drawn once and kept. */
private fun Modifier.glass(leaves: Boolean, look: CardColors, light: Glow?): Modifier = drawWithCache {
    val line = 1.dp.toPx()
    val radius = CornerRadius(20.dp.toPx())
    val card = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius)) }
    // 140 degrees, clockwise from the top.
    val angle = Math.toRadians(140.0)
    val direction = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
    val half = (size.width * abs(direction.x) + size.height * abs(direction.y)) / 2
    val center = Offset(size.width / 2, size.height / 2)
    val fill = Brush.linearGradient(listOf(look.from, look.to), center - direction * half, center + direction * half)

    fun leaf(inset: Float, top: Float, height: Float) = Path().apply {
        val corner = height - line / 2
        addRoundRect(RoundRect(inset, top - corner, size.width - inset, top + height, CornerRadius(corner)))
    }
    val below = Path().apply { addRect(Rect(0f, size.height, size.width, size.height + 40.dp.toPx())) }
    val near = leaf(12.dp.toPx(), size.height, 9.dp.toPx())
    val farClip = Path().apply { addRect(Rect(0f, size.height + 9.dp.toPx(), size.width, size.height + 40.dp.toPx())) }
    val far = leaf(26.dp.toPx(), size.height + 9.dp.toPx(), 8.dp.toPx())

    onDrawBehind {
        clipPath(card, ClipOp.Difference) {
            // Thin rings that get darker towards the card. The middle lies below the card and is not painted.
            for (step in 0 until 28) {
                val grow = (13.5f - step).dp.toPx()
                drawRoundRect(
                    look.shadow, Offset(-grow, 12.dp.toPx() - grow), Size(size.width + 2 * grow, size.height + 2 * grow),
                    CornerRadius(radius.x + grow.coerceAtLeast(-radius.x)), Stroke(1.dp.toPx()), alpha = 1 - .9914f.pow(step + 1),
                )
            }
        }
        if (leaves) {
            clipPath(below) {
                drawPath(near, look.near)
                drawPath(near, look.leafLine, style = Stroke(line))
            }
            clipPath(farClip) {
                drawPath(far, look.far)
                drawPath(far, look.leafLine, style = Stroke(line))
            }
        }
        if (look.base != null) {
            drawRoundRect(look.base, cornerRadius = radius)
            if (light != null) clipPath(card) {
                glow(light.second.value.copy(alpha = look.secondGlow), Offset(size.width, size.height * .55f), size.width * .7f, 260.dp.toPx())
                glow(light.first.value.copy(alpha = look.firstGlow), Offset.Zero, size.width * .9f, 240.dp.toPx())
            }
        }
        drawRoundRect(fill, cornerRadius = radius)
        drawRoundRect(
            look.line, Offset(line / 2, line / 2), Size(size.width - line, size.height - line),
            CornerRadius(radius.x - line / 2), style = Stroke(line),
        )
    }
}

/**
 * The main card of a page. There is only one on each page; every other box is [Outlined].
 * Inside it are the colours of a dark page, in both themes.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier, leaves: Boolean = false, onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(20.dp), content: @Composable ColumnScope.() -> Unit,
) {
    val tap = if (onClick != null) Modifier.clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClick = onClick) else Modifier
    val look = if (LocalDark.current) DarkCard else LightCard
    Column(modifier.fillMaxWidth().glass(leaves, look, LocalGlow.current).then(tap).padding(padding)) { PageTheme(dark = true) { content() } }
}

class Tab(val screen: Screen, val label: Int, val icon: Int, val selectedIcon: Int)

val MENU_HEIGHT = 64.dp

/** Space between the menu, the screen edges and the page above it. */
val MENU_GAP = 16.dp

/** Floats above the page. Only the open tab shows its name. */
@Composable
fun BottomMenu(tabs: List<Tab>, open: Screen, modifier: Modifier = Modifier, onOpen: (Screen) -> Unit) {
    val motion = LocalMotion.current
    val pill = RoundedCornerShape(32.dp)
    Row(
        modifier.fillMaxWidth().height(MENU_HEIGHT).shadow(10.dp, pill).background(palette.menu, pill)
            .border(1.dp, palette.menuLine, pill).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { tab ->
            val on = tab.screen == open
            val label = stringResource(tab.label)
            val change = if (motion) tween<Float>(PAGE_MS, easing = FastOutSlowInEasing) else snap()
            val width by animateFloatAsState(if (on) 2.1f else 1f, change, label = "tab")
            Row(
                Modifier.weight(width).fillMaxHeight().clip(CircleShape)
                    .background(if (on) colors.primary else Color.Transparent)
                    .selectable(on, role = Role.Tab) { onOpen(tab.screen) }
                    .semantics { contentDescription = label }.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                AppIcon(if (on) tab.selectedIcon else tab.icon, tint = if (on) colors.onPrimary else palette.menuIcon)
                if (on) {
                    Spacer(Modifier.width(8.dp))
                    FitText(label, 15, colors.onPrimary, FontWeight.SemiBold, Modifier.weight(1f, fill = false), maxScale = 1.2f)
                }
            }
        }
    }
}

/** What every sheet and dialog has behind its text: a soft light in the colour of the panel. */
fun Modifier.panelGlow(color: Color): Modifier = drawBehind {
    glow(color.copy(alpha = .2f), Offset(size.width / 2, 0f), size.width * .8f, 190.dp.toPx())
}
