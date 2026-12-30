package com.saver365.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.saver365.app.R
import com.saver365.app.data.CardColor
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Stats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Size of the shared picture. */
private val Export = IntSize(1080, 1350)

/** The card is always laid out this wide, so it looks the same on every phone and in the picture. */
private const val CARD_WIDTH = 360f
private const val DOT_COLUMNS = 25

/** Colours of one card. The dark and the green card use the light pastel accents. */
private class CardLook(val background: Color, val text: Color, val muted: Color, val strong: Color)

private fun look(color: CardColor): CardLook = when (color) {
    CardColor.GREEN -> CardLook(Color(0xFF1F6652), Color.White, Color(0xFFCFE3DB), Color.White)
    CardColor.DARK -> CardLook(Color(0xFF17201D), Color(0xFFECEEED), Color(0xFFA9B4B0), Color(0xFF86C5B1))
    CardColor.WHITE -> CardLook(Color.White, Color(0xFF1A1D1C), Color(0xFF5F6664), Color(0xFF1F6652))
}

private fun colorName(color: CardColor): Int = when (color) {
    CardColor.GREEN -> R.string.color_green
    CardColor.DARK -> R.string.color_dark
    CardColor.WHITE -> R.string.color_white
}

@Composable
fun ShareScreen(vm: AppViewModel, state: UiState, stats: Stats, layer: GraphicsLayer) {
    val settings = state.settings
    val corner = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(
            Modifier.widthIn(max = 320.dp).fillMaxWidth().aspectRatio(Export.width.toFloat() / Export.height)
                .border(1.dp, colors.outlineVariant, corner).clip(corner)
                // The same drawing also goes into the layer, scaled to the size of the picture.
                .drawWithContent {
                    val card = size // Read before recording, which changes size to that of the picture.
                    layer.record(size = Export) {
                        scale(Export.width / card.width, Export.height / card.height, Offset.Zero) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    drawContent()
                },
        ) {
            // Its own scale, so the phone's font size cannot push texts out of the card.
            CompositionLocalProvider(
                LocalDensity provides Density(constraints.maxWidth / CARD_WIDTH, fontScale = 1f),
                LocalDarkTheme provides (settings.shareColor != CardColor.WHITE),
            ) { ShareCard(vm, state, stats) }
        }

        Outlined {
            Row(
                Modifier.fillMaxWidth().toggleable(settings.shareAmount, role = Role.Switch) { vm.setShareAmount(it) }
                    .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(R.string.share_show_amount), Modifier.weight(1f), fontWeight = FontWeight.Medium)
                Switch(settings.shareAmount, onCheckedChange = null)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardColor.entries.forEach { color ->
                val on = color == settings.shareColor
                val look = look(color)
                val shape = RoundedCornerShape(12.dp)
                // The gap keeps the chosen outline visible around a swatch of the same colour.
                Box(
                    Modifier.weight(1f).border(if (on) 2.dp else 1.dp, if (on) colors.primary else colors.outlineVariant, shape).clip(shape)
                        .selectable(on, role = Role.RadioButton) { vm.setShareColor(color) }.padding(5.dp)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(8.dp)).background(look.background, RoundedCornerShape(8.dp))
                        .heightIn(min = 44.dp).padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(colorName(color)), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = look.text, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ShareCard(vm: AppViewModel, state: UiState, stats: Stats) {
    val look = look(state.settings.shareColor)
    // Counted in days like the figures below it. Money would show 100% too early after a big extra saving.
    val percent = percentText(stats.savedIndices.size.toFloat() / stats.challenge.length).replace(".0%", "%")
    val withAmount = state.settings.shareAmount
    Column(Modifier.fillMaxSize().background(look.background).padding(24.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(colorResource(R.color.brand)), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, Modifier.requiredSize(58.dp))
            }
            Text(stringResource(R.string.app_name), Modifier.weight(1f), color = look.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(vm.today.long(appLocale()), color = look.muted, fontSize = 13.sp, maxLines = 1)
        }
        Column {
            FitText(if (withAmount) state.money.text(stats.saved) else percent, 56, look.strong, FontWeight.Bold)
            FitText(
                if (withAmount) stringResource(R.string.share_saved_and_done, percent) else stringResource(R.string.share_done),
                16, look.muted, FontWeight.Medium,
            )
        }
        Dots(stats, look)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardStat("${stats.savedIndices.size}/${stats.challenge.length}", stringResource(R.string.share_days), look, Modifier.weight(1f))
            CardStat(stats.bestStreak.toString(), stringResource(R.string.share_best_streak), look, Modifier.weight(1f))
            CardStat("${stats.consistency}%", stringResource(R.string.consistency), look, Modifier.weight(1f))
        }
        FitText(stringResource(R.string.share_motto), 13, look.muted, FontWeight.Medium, Modifier.fillMaxWidth(), TextAlign.Center)
    }
}

@Composable
private fun CardStat(value: String, label: String, look: CardLook, modifier: Modifier) {
    Column(modifier) {
        FitText(value, 20, look.text, FontWeight.Bold)
        FitText(label, 12, look.muted, FontWeight.Normal)
    }
}

/** One line that gets smaller instead of being cut off. */
@Composable
private fun FitText(text: String, size: Int, color: Color, weight: FontWeight, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    BasicText(
        text, modifier, style = TextStyle(color = color, fontWeight = weight, textAlign = align), maxLines = 1, softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = size.sp, stepSize = .5.sp),
    )
}

/** One dot for every day: saved days in the colour of the month they stand for, missed days as a ring, later days pale. */
@Composable
private fun Dots(stats: Stats, look: CardLook) {
    val c = stats.challenge
    val rows = (c.length + DOT_COLUMNS - 1) / DOT_COLUMNS
    val monthColors = Accent.entries.associateWith { it.color }
    Canvas(Modifier.fillMaxWidth().aspectRatio(DOT_COLUMNS.toFloat() / rows)) {
        val step = size.width / DOT_COLUMNS
        val radius = step * .36f
        val line = step * .09f
        c.days.forEachIndexed { i, day ->
            val center = Offset((i % DOT_COLUMNS + .5f) * step, (i / DOT_COLUMNS + .5f) * step)
            when {
                day.saved -> drawCircle(monthColors.getValue(accentOf(Engine.dateOf(day.number, c.length).month)), radius, center)
                i < stats.today -> drawCircle(look.muted, radius - line / 2, center, style = Stroke(line))
                else -> drawCircle(look.text, radius, center, alpha = .14f)
            }
        }
    }
}

/** Writes the card as a PNG into the cache and opens Android's share sheet. Needs no storage permission. */
suspend fun shareCard(context: Context, layer: GraphicsLayer): Boolean {
    val uri = try {
        val picture = layer.toImageBitmap().asAndroidBitmap()
        withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "share").apply { mkdirs() }
            // Another app may still be reading a picture from a moment ago, so only older ones go.
            val now = System.currentTimeMillis()
            folder.listFiles()?.filter { now - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
            val file = File(folder, "365Saver-$now.png")
            val written = file.outputStream().use { picture.copy(Bitmap.Config.ARGB_8888, false).compress(Bitmap.CompressFormat.PNG, 100, it) }
            check(written)
            FileProvider.getUriForFile(context, context.packageName + ".share", file)
        }
    } catch (_: java.io.IOException) {
        return false
    } catch (e: IllegalStateException) {
        if (e is kotlin.coroutines.cancellation.CancellationException) throw e
        return false
    }
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri) // Lets the share sheet show a preview.
    context.startActivity(Intent.createChooser(send, null))
    return true
}
