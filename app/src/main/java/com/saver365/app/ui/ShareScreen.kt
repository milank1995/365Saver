package com.saver365.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.data.CardColor
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Stats
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Size of the shared picture. */
private val Export = IntSize(1080, 1350)

/** The card is always laid out this wide, so it looks the same on every phone and in the picture. */
private const val CARD_WIDTH = 360f
private const val DOT_COLUMNS = 25

/** The picture is the same in both themes, so its colours are its own. A card is a gradient from [top] to [bottom] with a soft [light]. The dark cards use the pastel accents. */
private class CardLook(val top: Color, val bottom: Color, val light: Color, val name: Int, val dark: Boolean = true) {
    val text = if (dark) Color.White else Color(0xFF1A1D1C)
    val muted = if (dark) Color(0xC4FFFFFF) else Color(0xFF5F6664)
    val later = if (dark) Color(0x26FFFFFF) else Color(0xFFDFE5E3)
    val missed = if (dark) Color(0x70FFFFFF) else Color(0xFFAEB5B3)
}

private fun look(color: CardColor): CardLook = when (color) {
    CardColor.GREEN -> CardLook(Color(0xFF2A8468), Color(0xFF0D2A22), Color(0xFF4FC09A), R.string.color_green)
    CardColor.BLUE -> CardLook(Color(0xFF2F6FAE), Color(0xFF0E2140), Color(0xFF5AA8EE), R.string.color_blue)
    CardColor.PLUM -> CardLook(Color(0xFF7A4B9C), Color(0xFF28143C), Color(0xFFE07FB0), R.string.color_plum)
    CardColor.DARK -> CardLook(Color(0xFF26302C), Color(0xFF0B100E), Color(0xFF3F5A50), R.string.color_dark)
    CardColor.WHITE -> CardLook(Color.White, Color(0xFFEEF3F1), Color(0xFFBFE5D8), R.string.color_white, dark = false)
}

@Composable
fun ShareScreen(vm: AppViewModel, state: UiState, stats: Stats, layer: GraphicsLayer) {
    val settings = state.settings
    val corner = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(
            Modifier.padding(bottom = 4.dp).fillMaxWidth(.86f).widthIn(max = 340.dp).aspectRatio(Export.width.toFloat() / Export.height)
                .shadow(16.dp, corner).clip(corner)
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
                LocalPalette provides if (settings.shareColor == CardColor.WHITE) LightSheet else DarkPage,
            ) { ShareCard(vm, state, stats) }
        }

        val percent = stringResource(R.string.share_percent)
        val amount = stringResource(R.string.amount)
        Segments(Tap.SHARE_MODE, listOf(false, true), settings.shareAmount, label = { if (it) amount else percent }) { vm.setShareAmount(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CardColor.entries.forEach { color ->
                val on = color == settings.shareColor
                val look = look(color)
                val name = stringResource(look.name)
                Box(
                    Modifier.size(48.dp).clip(CircleShape).choosable(Tap.SHARE_COLOR, on) { vm.setShareColor(color) }.semantics { contentDescription = name }
                        .then(if (on) Modifier.padding(3.dp).border(2.dp, colors.onSurface, CircleShape).padding(5.dp) else Modifier.padding(8.dp))
                        .background(Brush.linearGradient(listOf(look.top, look.bottom)), CircleShape).border(1.dp, palette.sampleLine, CircleShape),
                )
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
    val big = if (withAmount) state.money.headline(stats.saved) else percent
    Column(
        Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.linearGradient(0f to look.top, .75f to look.bottom, end = Offset(size.width * .6f, size.height)))
            glow(look.light.copy(alpha = .55f), Offset(size.width * .92f, size.height * .2f), size.width * .53f, size.width * .53f)
        }.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppIcon(R.drawable.ic_logo, tint = look.text)
            Text(stringResource(R.string.app_name), Modifier.weight(1f), color = look.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(vm.today.long(appLocale()), color = look.muted, fontSize = 13.sp, maxLines = 1)
        }
        Column {
            FittedNumber(big, big, 64, 1f, color = look.text)
            FitText(
                if (withAmount) stringResource(R.string.share_saved_and_done, percent) else stringResource(R.string.share_done),
                16, look.muted, FontWeight.Normal,
            )
        }
        Dots(stats, look)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardStat("${stats.savedIndices.size} / ${stats.challenge.length}", stringResource(R.string.share_days), Accent.ORANGE, look, Modifier.weight(1.1f))
            CardStat(countResource(R.plurals.days_count, stats.bestStreak), stringResource(R.string.share_best_streak), Accent.ROSE, look, Modifier.weight(1.1f))
            CardStat(stringResource(R.string.part_of, stats.savedIndices.size.toString(), stats.daysSoFar.toString()), stringResource(R.string.consistency), Accent.BLUE, look, Modifier.weight(1.1f))
        }
        FitText(stringResource(R.string.share_motto), 13, look.text, FontWeight.SemiBold, Modifier.fillMaxWidth())
    }
}

@Composable
private fun CardStat(value: String, label: String, accent: Accent, look: CardLook, modifier: Modifier) {
    Column(modifier) {
        FitText(value, 19, accent.color, FontWeight.Bold)
        FitText(label, 12, look.muted, FontWeight.Normal)
    }
}

/** One dot for every day: saved days in the colour of the month they stand for, missed days as a ring, later days pale. */
@Composable
private fun Dots(stats: Stats, look: CardLook) {
    val c = stats.challenge
    val rows = (c.length + DOT_COLUMNS - 1) / DOT_COLUMNS
    val monthColors = Accent.entries.associateWith { it.color }
    Canvas(Modifier.fillMaxWidth().aspectRatio(DOT_COLUMNS.toFloat() / rows)) {
        val step = size.width / DOT_COLUMNS
        val radius = step * .38f
        val line = step * .09f
        c.days.forEachIndexed { i, day ->
            val center = Offset((i % DOT_COLUMNS + .5f) * step, (i / DOT_COLUMNS + .5f) * step)
            when {
                day.saved -> drawCircle(monthColors.getValue(accentOf(Engine.dateOf(day.number, c.length).month)), radius, center)
                i < stats.today -> drawCircle(look.missed, radius - line / 2, center, style = Stroke(line))
                else -> drawCircle(look.later, radius, center)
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
