package com.saver365.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.logic.Country
import com.saver365.app.logic.Place
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val colors @Composable get() = MaterialTheme.colorScheme

// Dates. Hinglish uses English month names.

@Composable
fun appLocale(): Locale = dateLocale(textLocale())

fun dateLocale(locale: Locale): Locale =
    if (locale.language == "hi" && locale.script != "Latn") Locale.forLanguageTag("hi-IN") else Locale.ENGLISH

fun LocalDate.long(locale: Locale): String = format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
fun LocalDate.dayMonth(locale: Locale): String = format(DateTimeFormatter.ofPattern("d MMM", locale))
fun LocalDate.monthName(locale: Locale): String = month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
fun LocalDate.shortMonth(locale: Locale): String = month.getDisplayName(TextStyle.SHORT_STANDALONE, locale)

/** For example 15.3%. */
fun percentText(part: Float): String = String.format(Locale.ENGLISH, "%.1f%%", part * 100)

// Room for text

/** True when the phone is so narrow, or its font so big, that two texts next to each other would break. */
@Composable
fun isTight(): Boolean = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale < 280f

/** One line that gets smaller instead of being cut off. [maxScale] limits the phone font, so that short labels in a row look the same. */
@Composable
fun FitText(text: String, size: Int, color: Color, weight: FontWeight, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, maxScale: Float = 2f) {
    val largest = with(LocalDensity.current) { minOf(size.sp.toPx(), size.dp.toPx() * maxScale).toSp() }
    BasicText(
        text, modifier, style = LocalTextStyle.current.merge(color = color, fontSize = largest, fontWeight = weight, textAlign = align, lineHeight = 1.3.em),
        maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(minFontSize = 5.sp, maxFontSize = largest, stepSize = .5.sp),
    )
}

/**
 * A big amount in one line. The size is made for [widest], so a number that is still running keeps its size.
 * [maxScale] limits the phone font.
 */
@Composable
fun FittedNumber(text: String, widest: String, size: Int, maxScale: Float, modifier: Modifier = Modifier, color: Color = colors.onSurface) = BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    // Hindi letters hang together. Pulled closer they are measured too narrow, and the line breaks.
    val hindi = widest.any { it in '\u0900'..'\u097F' }
    val style = LocalTextStyle.current.merge(
        color = color, fontWeight = FontWeight.Bold, letterSpacing = if (hindi) 0.em else (-.03).em, fontFeatureSettings = "tnum", lineHeight = 1.1.em,
    )
    val largest = size.dp * minOf(density.fontScale, maxScale)
    val fontSize = remember(widest, largest, constraints.maxWidth, style, density) {
        val width = measurer.measure(widest, style.copy(fontSize = with(density) { largest.toSp() }), maxLines = 1, softWrap = false).size.width
        val fit = if (width <= constraints.maxWidth) largest else largest * (constraints.maxWidth * .99f / width)
        // Turned into sp last: with a big phone font, half as many sp are not half as wide.
        with(density) { fit.toSp() }
    }
    BasicText(text, style = style.copy(fontSize = fontSize), maxLines = 1, softWrap = false)
}

/** Two buttons next to each other, or below each other when it is tight. */
@Composable
fun ButtonPair(modifier: Modifier = Modifier, firstWeight: Float = 1f, gap: Int = 8, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (isTight()) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(gap.dp)) { first(Modifier); second(Modifier) }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap.dp)) { first(Modifier.weight(firstWeight)); second(Modifier.weight(1f)) }
    }
}

// Building blocks

@Composable
fun AppIcon(@DrawableRes id: Int, modifier: Modifier = Modifier, size: Int = 24, tint: Color = colors.onSurface, label: String? = null) {
    Icon(painterResource(id), contentDescription = label, modifier = modifier.size(size.dp), tint = tint)
}

@Composable
fun RoundIcon(@DrawableRes id: Int, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(colors.surfaceVariant).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { AppIcon(id, label = label, tint = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = .3f)) }
}

/** An icon on a small coloured tile. */
@Composable
fun IconTile(@DrawableRes id: Int, accent: Accent) {
    Box(Modifier.size(38.dp).background(accent.tint(), RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
        AppIcon(id, size = 22, tint = accent.color)
    }
}

/** The one main button of a page or a panel: white on the dark pages, green on a sheet, red when it erases something. */
@Composable
fun PrimaryButton(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null, erases: Boolean = false, onClick: () -> Unit,
) {
    val look = if (erases) {
        ButtonDefaults.buttonColors(Accent.ROSE.color, if (LocalGround.current == Ground.DARK_SHEET) Color(0xFF2B0B13) else Color.White)
    } else if (LocalGround.current == Ground.PAGE) {
        ButtonDefaults.buttonColors(Color.White, Night, Color.White.copy(alpha = .14f), Color.White.copy(alpha = .5f))
    } else {
        ButtonDefaults.buttonColors(disabledContainerColor = colors.outlineVariant, disabledContentColor = colors.onSurfaceVariant)
    }
    Button(
        onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled, shape = CircleShape, colors = look,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            AppIcon(icon, size = 20, tint = LocalContentColor.current)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** A flat button on a page, for what can be done besides the main thing. */
@Composable
fun SoftButton(text: String, @DrawableRes icon: Int, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().graphicsLayer { alpha = if (enabled) 1f else .4f }.clip(CircleShape).background(colors.surfaceVariant)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        AppIcon(icon, size = 20)
        FitText(text, 15, colors.onSurface, FontWeight.SemiBold, Modifier.weight(1f, fill = false))
    }
}

/** The small button in the corner of a card. */
@Composable
fun CornerButton(text: String, @DrawableRes icon: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.graphicsLayer { alpha = if (enabled) 1f else .4f }.clip(CircleShape).background(colors.surfaceVariant)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).heightIn(min = 36.dp).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppIcon(icon, size = 16)
        FitText(text, 13, colors.onSurface, FontWeight.Medium, maxScale = if (isTight()) 1.2f else 1.6f)
    }
}

/** What a card is about, in its colour. */
@Composable
fun RowScope.HeadLabel(@DrawableRes icon: Int?, text: String, accent: Accent, iconModifier: Modifier = Modifier) {
    if (icon != null) AppIcon(icon, iconModifier, size = 20, tint = accent.color)
    FitText(text, 15, accent.color, FontWeight.SemiBold, Modifier.weight(1f))
}

/** A flat box with a title. */
@Composable
fun TitledBox(title: String?, content: @Composable ColumnScope.() -> Unit) = Outlined(Modifier.padding(top = 12.dp)) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        if (title != null) Text(title, Modifier.padding(bottom = 10.dp), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
        content()
    }
}

/** Tall phones get a little more room for the chart and the days of a month. */
@Composable
fun isTall(): Boolean = LocalConfiguration.current.screenHeightDp >= 820

/** The second choice is plain text, so that it never competes with the main button. */
@Composable
fun SecondaryButton(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null, color: Color = colors.onSurfaceVariant, onClick: () -> Unit,
) {
    TextButton(
        onClick, modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled, shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            AppIcon(icon, size = 20, tint = color)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

/** A small square button with an icon above its name. */
@Composable
fun Tile(@DrawableRes icon: Int, accent: Accent, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(if (LocalGround.current == Ground.PAGE) colors.surface else colors.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 84.dp).padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        AppIcon(icon, size = 26, tint = accent.color)
        Text(text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

/** Tiles of the same size, [perRow] next to each other or fewer when it is tight. */
@Composable
fun TileRow(perRow: Int, modifier: Modifier = Modifier, vararg tiles: @Composable (Modifier) -> Unit) {
    val fit = if (!isTight()) perRow else if (perRow == 4) 2 else 1
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.toList().chunked(fit).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { tile -> tile(Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

/** A flat row on a panel. */
@Composable
fun PlainRow(title: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, end: @Composable RowScope.() -> Unit) = Outlined(modifier) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        end()
    }
}

/** The app's own switch, 50 x 30. The row around it takes the tap. */
@Composable
fun OnOff(on: Boolean) {
    val place by animateFloatAsState(if (on) 1f else 0f, if (LocalMotion.current) tween(150) else snap(), label = "switch")
    val knob = if (on && LocalGround.current == Ground.PAGE) Night else Color.White
    Box(Modifier.size(50.dp, 30.dp).background(if (on) colors.primary else colors.outlineVariant, CircleShape)) {
        Box(Modifier.offset { IntOffset((3.dp + 20.dp * place).roundToPx(), 3.dp.roundToPx()) }.size(24.dp).background(knob, CircleShape))
    }
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) {
    Text(text, modifier, color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp, textAlign = align)
}

/** A flat box. It gets an outline when it is chosen; [tinted] gives it a soft background in its colour. */
@Composable
fun Outlined(
    modifier: Modifier = Modifier, selected: Boolean = false, corner: Int = 20, accent: Accent = Accent.GREEN, tinted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner.dp)
    val back = if (tinted) accent.tint(.12f) else if (LocalGround.current == Ground.PAGE) colors.surface else colors.surfaceVariant
    Column(
        modifier.fillMaxWidth().clip(shape).background(back)
            .then(if (selected) Modifier.border(2.dp, accent.color, shape) else Modifier),
        content = content,
    )
}

/** One choice in a list, with a radio button. */
@Composable
fun ChoiceRow(
    title: String, selected: Boolean, modifier: Modifier = Modifier, subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null, onClick: () -> Unit,
) {
    Outlined(modifier, selected) {
        Row(
            Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Muted(subtitle)
            }
            RadioButton(selected, onClick = null)
        }
    }
}

/** A row that opens something. */
@Composable
fun LinkRow(
    title: String, modifier: Modifier = Modifier, subtitle: String? = null, value: String? = null,
    leading: @Composable () -> Unit, onClick: () -> Unit,
) {
    val tight = isTight()
    Outlined(modifier) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading()
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Muted(subtitle)
                if (value != null && tight) Text(value, fontWeight = FontWeight.SemiBold)
            }
            if (value != null && !tight) Text(value, fontWeight = FontWeight.SemiBold)
            AppIcon(R.drawable.ic_next, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
fun SymbolBadge(symbol: String, accent: Accent) {
    Box(Modifier.size(40.dp).background(accent.tint(), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        FitText(symbol, if (symbol.length > 2) 12 else 17, accent.color, FontWeight.Bold, Modifier.padding(horizontal = 4.dp), maxScale = 1.3f)
    }
}

@Composable
fun Tag(text: String, @DrawableRes icon: Int? = null, accent: Accent = Accent.GREEN) {
    Row(
        Modifier.background(if (LocalGround.current == Ground.PAGE) colors.surfaceVariant else accent.tint(), RoundedCornerShape(7.dp)).padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) AppIcon(icon, size = 18, tint = accent.color)
        Text(text, color = accent.color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Bar(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(colors.outlineVariant)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(colors.primary))
    }
}

/** Choices in one long pill; the chosen one is white with dark text. Two in a row when it is tight. */
@Composable
fun <T> Segments(
    items: List<T>, selected: T?, modifier: Modifier = Modifier, icon: ((T) -> Int)? = null, accent: (T) -> Accent = { Accent.GREEN }, label: @Composable (T) -> String, onSelect: (T) -> Unit,
) {
    val page = LocalGround.current == Ground.PAGE
    val chosen = if (page) Color.White else if (LocalGround.current == Ground.DARK_SHEET) colors.surfaceContainerHighest else colors.surface
    Column(modifier.fillMaxWidth().background(colors.surfaceVariant, RoundedCornerShape(26.dp)).padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.chunked(if (isTight()) 2 else items.size).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { item ->
                    val on = item == selected
                    val main = if (page && on) Night else accent(item).color
                    Row(
                        Modifier.weight(1f).clip(CircleShape).background(if (on) chosen else Color.Transparent)
                            .selectable(on, role = Role.RadioButton) { onSelect(item) }
                            .heightIn(min = 44.dp).padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        if (icon != null) AppIcon(icon(item), size = 20, tint = main)
                        FitText(label(item), 15, if (on) main else colors.onSurface, if (on) FontWeight.SemiBold else FontWeight.Medium, Modifier.weight(1f, fill = false))
                    }
                }
            }
        }
    }
}

@Composable
fun placeName(place: Place): String = stringResource(
    when (place) {
        Place.BANK -> R.string.place_bank
        Place.UPI -> R.string.place_upi
        Place.CASH -> R.string.place_cash
        Place.OTHER -> R.string.place_other
    },
)

fun placeIcon(place: Place): Int = when (place) {
    Place.BANK -> R.drawable.ic_bank
    Place.UPI -> R.drawable.ic_upi
    Place.CASH -> R.drawable.ic_payments
    Place.OTHER -> R.drawable.ic_wallet
}

fun placesFor(country: Country): List<Place> = listOf(Place.BANK, if (country.code == "IN") Place.UPI else Place.OTHER, Place.CASH)

@Composable
fun PlacePicker(state: UiState, onSelect: (Place) -> Unit) {
    Segments(placesFor(state.country), state.settings.place, icon = ::placeIcon, accent = { accentOf(it) }, label = { placeName(it) }, onSelect = onSelect)
}

/** Label on the left, value on the right, with a line below. */
@Composable
fun InfoRow(label: String, value: String) {
    if (isTight()) {
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.onSurfaceVariant)
            Text(value, fontWeight = FontWeight.SemiBold)
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, Modifier.weight(1f), color = colors.onSurfaceVariant)
            Text(value, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
        }
    }
    HorizontalDivider(color = colors.outlineVariant)
}
