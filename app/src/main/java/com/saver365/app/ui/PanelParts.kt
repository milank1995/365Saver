package com.saver365.app.ui

import com.saver365.app.logic.Money
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.AnnotatedString
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.saver365.app.growth.Tap

/** The title of a panel without a badge. */
@Composable
fun PanelTitle(text: String) = Text(
    text, Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, bottom = 20.dp),
    fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
)

/** The title of a panel that begins on the left. The cross to close it stands beside it. */
@Composable
fun SheetTitle(text: String) = Text(text, Modifier.padding(end = 40.dp, bottom = 16.dp), fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)

/** Every panel opens the same way: a coloured badge, a title and at most one line. [small] leaves room for the keyboard. */
@Composable
fun PanelHead(@DrawableRes icon: Int, accent: Accent, title: String, text: String? = null, small: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(bottom = if (small) 4.dp else 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.padding(bottom = if (small) 8.dp else 12.dp).size(if (small) 52.dp else 64.dp)
                .background(accent.tint(.18f), RoundedCornerShape(if (small) 18.dp else 22.dp)),
            contentAlignment = Alignment.Center,
        ) { AppIcon(icon, size = if (small) 26 else 32, tint = accent.color) }
        Text(
            title, Modifier.padding(horizontal = 32.dp), fontSize = if (small) 17.sp else 22.sp, lineHeight = if (small) 24.sp else 30.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        if (text != null) Text(text, Modifier.padding(top = 4.dp), color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Shows 4,500 while 4500 is typed. The cursor stays beside the same digit. */
private fun separators(money: Money) = VisualTransformation { typed ->
    val amount = money.typed(typed.text)
    TransformedText(AnnotatedString(amount.text), object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = amount.toShown(offset)
        override fun transformedToOriginal(offset: Int) = amount.toTyped(offset)
    })
}

/** One big amount in the middle. The keyboard comes up at once when it is the only thing to do ([typeNow]). With little [room] the figures get smaller. */
@Composable
fun AmountInput(money: Money, typed: String, label: String, typeNow: Boolean = true, room: Dp = Dp.Unspecified, onType: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (typeNow) focus.requestFocus() }
    var field by remember { mutableStateOf(TextFieldValue(typed, TextRange(typed.length))) }
    // A quick amount was tapped.
    if (field.text != typed) field = TextFieldValue(typed, TextRange(typed.length))
    val symbol = money.country.symbol
    val length = remember(money, typed) { money.typed(typed).text.length }
    val look = remember(money) { separators(money) }
    val size = when { length > 10 -> 30; length > 7 -> 40; else -> 52 }
    val style = LocalTextStyle.current.merge(color = colors.onSurface, fontSize = if (room == Dp.Unspecified) size.sp else with(LocalDensity.current) { min(size.dp, (room - 14.dp * symbol.length - 6.dp) / (.62f * length.coerceAtLeast(2))).toSp() }, lineHeight = 1.15.em, fontWeight = FontWeight.Bold, letterSpacing = (-.03).em)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Text(symbol, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
        BasicTextField(
            field, { if (it.text.length <= 13) { field = it; onType(it.text) } },
            Modifier.width(IntrinsicSize.Min).widthIn(min = 36.dp).focusRequester(focus).semantics { contentDescription = label },
            textStyle = style, singleLine = true, visualTransformation = look, cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            decorationBox = { inner -> Box { if (typed.isEmpty()) Text("0", style = style, color = colors.outlineVariant); inner() } },
        )
    }
}

/** Says what the typed amount leads to. The [strong] part stands out, in red when the amount is [wrong]. */
@Composable
fun LiveLine(text: String, strong: String? = null, wrong: Boolean = false, align: TextAlign = TextAlign.Center) {
    val color = if (wrong) Accent.ROSE.color else colors.primary
    val shown = buildAnnotatedString {
        append(text)
        val at = if (strong.isNullOrEmpty()) -1 else text.lastIndexOf(strong)
        if (strong != null && at >= 0) addStyle(SpanStyle(color, fontWeight = FontWeight.SemiBold), at, at + strong.length)
    }
    Text(shown, Modifier.fillMaxWidth().heightIn(min = 22.dp).padding(bottom = 16.dp), color = colors.onSurfaceVariant, fontSize = 15.sp, textAlign = align)
}

/** Amounts that need no typing. [amounts] are in minor units. */
@Composable
fun QuickAmounts(state: UiState, amounts: List<Long>, typed: String, onPick: (String) -> Unit) {
    val now = state.money.parse(typed)
    Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        amounts.chunked(if (isTight()) 2 else 4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { amount ->
                    val on = amount == now
                    Box(
                        Modifier.weight(1f).heightIn(min = 44.dp).clip(CircleShape).background(if (on) Accent.GREEN.tint(.2f) else colors.surfaceVariant)
                            .choosable(Tap.QUICK_AMOUNT, on, role = Role.Button) { onPick(state.money.input(amount)) }.padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) { FitText(state.money.text(amount), 13, if (on) colors.primary else colors.onSurface, if (on) FontWeight.SemiBold else FontWeight.Medium) }
                }
            }
        }
    }
}
