package com.saver365.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.logic.Place
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val colors @Composable get() = MaterialTheme.colorScheme

// Dates. Hinglish uses English month names.

@Composable
fun appLocale(): Locale {
    val locale = textLocale()
    return if (locale.language == "hi" && locale.script != "Latn") Locale.forLanguageTag("hi-IN") else Locale.ENGLISH
}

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

/** Two buttons next to each other, or below each other when it is tight. */
@Composable
fun ButtonPair(modifier: Modifier = Modifier, firstWeight: Float = 1f, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (isTight()) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) { first(Modifier); second(Modifier) }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) { first(Modifier.weight(firstWeight)); second(Modifier.weight(1f)) }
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
        Modifier.size(48.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(42.dp).background(colors.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
            AppIcon(id, label = label, tint = if (enabled) colors.onSurface else colors.outlineVariant)
        }
    }
}

/** An icon on a small coloured tile. */
@Composable
fun IconTile(@DrawableRes id: Int, accent: Accent) {
    Box(Modifier.size(38.dp).background(accent.tint(), RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
        AppIcon(id, size = 22, tint = accent.color)
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled,
        shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}

@Composable
fun SecondaryButton(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null, onClick: () -> Unit,
) {
    OutlinedButton(
        onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled,
        shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, colors.outlineVariant),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            AppIcon(icon, size = 20)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = if (enabled) colors.onSurface else colors.onSurfaceVariant, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) {
    Text(text, modifier, color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp, textAlign = align)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 24.dp, bottom = 10.dp), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
}

/** A box with a thin outline. The outline gets stronger when it is chosen; [tinted] gives it a soft background. */
@Composable
fun Outlined(
    modifier: Modifier = Modifier, selected: Boolean = false, corner: Int = 14, accent: Accent = Accent.GREEN, tinted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner.dp)
    val line = if (selected) accent.color else if (tinted) accent.tint(.28f) else colors.outlineVariant
    Column(
        modifier.fillMaxWidth().clip(shape)
            .then(if (tinted) Modifier.background(accent.tint(.08f)) else Modifier)
            .border(if (selected) 2.dp else 1.dp, line, shape),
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
fun SymbolBadge(symbol: String) {
    Box(Modifier.size(40.dp).background(colors.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
        FitText(symbol, if (symbol.length > 2) 12 else 16, colors.onSurface, FontWeight.SemiBold, Modifier.padding(horizontal = 4.dp))
    }
}

@Composable
fun Tag(text: String, @DrawableRes icon: Int? = null, accent: Accent = Accent.GREEN) {
    Row(
        Modifier.background(accent.tint(), RoundedCornerShape(7.dp)).padding(horizontal = 9.dp, vertical = 4.dp),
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

/** Equal boxes in a row where one is chosen. Two in a row when it is tight. */
@Composable
fun <T> Segments(
    items: List<T>, selected: T?, modifier: Modifier = Modifier, icon: ((T) -> Int)? = null, accent: (T) -> Accent = { Accent.GREEN }, label: @Composable (T) -> String, onSelect: (T) -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(if (isTight()) 2 else items.size).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    val on = item == selected
                    val shape = RoundedCornerShape(10.dp)
                    val main = accent(item)
                    Row(
                        Modifier.weight(1f).clip(shape)
                            .background(if (on) main.tint(.09f) else colors.surface)
                            .border(if (on) 2.dp else 1.dp, if (on) main.color else colors.outlineVariant, shape)
                            .selectable(on, role = Role.RadioButton) { onSelect(item) }
                            .heightIn(min = 48.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    ) {
                        val tint = if (on) main.color else colors.onSurface
                        if (icon != null) AppIcon(icon(item), size = 20, tint = main.color)
                        FitText(label(item), 14, tint, if (on) FontWeight.SemiBold else FontWeight.Medium, Modifier.weight(1f, fill = false))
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

@Composable
fun PlacePicker(state: UiState, onSelect: (Place) -> Unit) {
    val items = listOf(Place.BANK, if (state.country.code == "IN") Place.UPI else Place.OTHER, Place.CASH)
    Segments(items, state.settings.place, icon = ::placeIcon, accent = { accentOf(it) }, label = { placeName(it) }, onSelect = onSelect)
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
