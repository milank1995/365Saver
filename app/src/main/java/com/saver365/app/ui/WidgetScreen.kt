package com.saver365.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.widget.WidgetTexts

/** The widget in both sizes on a home screen that is only a picture. The texts are the real ones, and it is the same in both themes. */
@Composable
fun WidgetScreen(vm: AppViewModel, state: UiState) = PageTheme(dark = true) {
    val resources = LocalTexts.current
    val texts = remember(resources, state, vm.today) { WidgetTexts(resources::getString, state.challenge, state.money, vm.today) }
    val density = LocalDensity.current
    // A picture, so the phone's font size changes it only a little.
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.15f))) {
        Column(
            Modifier.fillMaxWidth().clearAndSetSemantics {}.clip(RoundedCornerShape(28.dp)).background(Color(0xFF1C1F3D)).drawBehind {
                glow(Color(0xFF2F74B8), Offset(size.width, size.height * .4f), size.width * .9f, size.height * .6f)
                glow(Color(0xFF7A5BBD), Offset(size.width * .1f, 0f), size.width * .9f, size.height * .6f)
            }.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        ) {
            Text("9:30", Modifier.fillMaxWidth(), fontSize = 52.sp, lineHeight = 60.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center)
            Text(
                "${vm.today.dayOfMonth} ${vm.today.monthName(appLocale())}", Modifier.fillMaxWidth().padding(bottom = 20.dp),
                color = colors.onSurface.copy(alpha = .85f), fontSize = 13.sp, textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WidgetBox(Modifier.weight(1f).height(132.dp)) {
                    Label(texts.label)
                    FitText(texts.amount, 34, colors.onSurface, FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppIcon(texts.icon, size = 18, tint = Accent.GREEN.color)
                        FitText(texts.status, 13, Accent.GREEN.color, FontWeight.SemiBold)
                    }
                }
                Column(Modifier.weight(1f).height(132.dp), verticalArrangement = Arrangement.SpaceAround) {
                    Apps(R.drawable.ic_mail, R.drawable.ic_camera)
                    Apps(R.drawable.ic_chat, R.drawable.ic_call)
                }
            }
            WidgetBox(Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 110.dp)) {
                Label(stringResource(R.string.total_saved))
                FitText(texts.total, 34, colors.onSurface, FontWeight.Bold)
                Bar(texts.part, Modifier.padding(top = 8.dp, bottom = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Label(texts.dayLine, Modifier.weight(1f))
                    Label(texts.todayLine, Modifier.weight(1f), TextAlign.End)
                }
            }
            Box(Modifier.padding(top = 16.dp)) { Apps(R.drawable.ic_call, R.drawable.ic_chat, R.drawable.ic_mail, R.drawable.ic_camera) }
        }
    }
}

@Composable
private fun WidgetBox(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.shadow(8.dp, shape).background(Brush.linearGradient(0f to Color(0xFF2F8F70), .7f to Night), shape).padding(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) =
    FitText(text, 12, colors.onSurfaceVariant, FontWeight.Normal, modifier, align)

@Composable
private fun Apps(@DrawableRes vararg icons: Int) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
    icons.forEach {
        Box(Modifier.size(48.dp).background(Color(0x2EFFFFFF), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { AppIcon(it) }
    }
}
