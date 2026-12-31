package com.saver365.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Country
import com.saver365.app.logic.DOUBLE_MAX
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.PlanFigures
import com.saver365.app.logic.StartRules
import java.time.LocalDate
import java.time.YearMonth

private class Language(val tag: String, val name: String, val sign: String, val accent: Accent)

private val Hindi = Language("hi", "हिन्दी", "अ", Accent.ORANGE)
private val English = Language("en", "English", "A", Accent.BLUE)
private val Hinglish = Language("hi-Latn", "Hinglish", "Aa", Accent.GREEN)

@Composable
fun currentLanguage(): String {
    val locale = textLocale()
    return when {
        locale.language != "hi" -> "en"
        locale.script == "Latn" -> "hi-Latn"
        else -> "hi"
    }
}

fun languageName(tag: String): String = listOf(Hindi, English, Hinglish).first { it.tag == tag }.name

/** Mint or green when it is chosen, like every choice on a page. */
@Composable
private fun RowScope.Tile(button: Tap, selected: Boolean, height: Int, onClick: () -> Unit, raised: Boolean = false, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Column(
        Modifier.weight(1f).then(if (raised && selected) Modifier.offset(y = (-2).dp).shadow(8.dp, shape) else Modifier)
            .height((height * scale).dp).then(if (selected) Modifier.clip(shape).background(palette.chosen) else Modifier.flatBox(shape))
            .choosable(button, selected, onClick = onClick).padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) { content() }
}

/** The colour of a text on a tile. */
@Composable
private fun onTile(chosen: Boolean, color: Color = colors.onSurface): Color = palette.onChosen?.takeIf { chosen } ?: color

@Composable
fun LanguageScreen(state: UiState, firstStart: Boolean, phoneCountry: String, onSelect: (String) -> Unit, onCountry: () -> Unit) {
    val current = currentLanguage()
    DemoCard(state, Modifier.padding(bottom = if (firstStart) 32.dp else 36.dp))
    if (firstStart) {
        // Always as high as two lines, so that the tiles stay in place when the language changes.
        Text(stringResource(R.string.first_headline), Modifier.padding(bottom = 20.dp), fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, minLines = 2)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        (if (phoneCountry == "IN") listOf(Hindi, English, Hinglish) else listOf(English, Hindi, Hinglish)).forEach { language ->
            val on = language.tag == current
            Tile(Tap.LANGUAGE_CHOICE, on, 88, { onSelect(language.tag) }) {
                FitText(language.sign, 26, if (on) palette.onChosenSoft else language.accent.color, FontWeight.Bold, maxScale = 1.4f)
                FitText(language.name, 13, onTile(on), if (on) FontWeight.SemiBold else FontWeight.Medium, maxScale = 1.5f)
            }
        }
    }
    if (firstStart) {
        LinkRow(
            Tap.COUNTRY, state.country.displayName(appLocale()), Modifier.padding(top = 12.dp),
            leading = { SymbolBadge(state.country.symbol, Accent.GREEN) }, onClick = onCountry,
        )
    }
}

private val BadgeColors = listOf(Accent.BLUE, Accent.ROSE, Accent.GREEN, Accent.ORANGE, Accent.TEAL, Accent.VIOLET)

@Composable
fun CountryScreen(state: UiState, phoneCountry: String, onSelect: (Country) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val locale = appLocale()
    val found = AppViewModel.allCountries(phoneCountry).withIndex().filter { (_, it) ->
        "${it.name} ${it.displayName(locale)} ${it.code} ${it.symbol}".contains(query.trim(), ignoreCase = true)
    }
    TextField(
        query, { query = it }, Modifier.fillMaxWidth().flatBox(RoundedCornerShape(20.dp)), singleLine = true, shape = RoundedCornerShape(20.dp),
        placeholder = { Text(stringResource(R.string.country_search)) },
        leadingIcon = { AppIcon(R.drawable.ic_search, tint = colors.onSurfaceVariant) },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = colors.onSurface,
        ),
    )
    val (own, others) = found.partition { it.value.code == phoneCountry }
    listOf(R.string.country_detected to own, R.string.all_countries to others).forEach { (title, countries) ->
        if (countries.isEmpty()) return@forEach
        Text(stringResource(title), Modifier.padding(top = 20.dp, bottom = 12.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
        Outlined {
            countries.forEachIndexed { row, (i, country) ->
                if (row > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant)
                val on = country.code == state.country.code
                Row(
                    Modifier.fillMaxWidth().choosable(Tap.COUNTRY_CHOICE, on) { onSelect(country) }.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SymbolBadge(country.symbol, BadgeColors[i % BadgeColors.size])
                    Text(country.displayName(locale), Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    if (on) AppIcon(R.drawable.ic_check_circle, tint = Accent.GREEN.color)
                }
            }
        }
    }
    if (found.isEmpty()) Text(stringResource(R.string.country_none), Modifier.padding(top = 24.dp))
}

// Start date

@Composable
fun StartDateScreen(vm: AppViewModel) {
    val locale = appLocale()
    val draft = vm.draft
    val today = vm.today
    val latest = StartRules.latest(today)
    // How far the shown month is from the month of the chosen day.
    var turned by rememberSaveable { mutableIntStateOf(0) }
    val month = YearMonth.from(draft.start).plusMonths(turned.toLong())
    val pick = { date: LocalDate -> turned = 0; vm.setDraftStart(date) }

    GlassCard {
        FitText("${draft.start.dayOfMonth} ${draft.start.monthName(locale)} ${draft.start.year}", 30, colors.onSurface, FontWeight.Bold, maxScale = 1.3f)
        Text(
            stringResource(R.string.until_date, draft.end.long(locale)) + ", " + countResource(R.plurals.days_count, draft.order.size),
            color = colors.onSurfaceVariant, minLines = if (isTight()) 2 else 1,
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitText("${month.atDay(1).monthName(locale)} ${month.year}", 15, accentOf(draft.start.month).color, FontWeight.SemiBold, Modifier.weight(1f))
            RoundIcon(Tap.PREVIOUS_MONTH, R.drawable.ic_prev, stringResource(R.string.previous_month), month > YearMonth.from(today)) { turned-- }
            RoundIcon(Tap.NEXT_MONTH, R.drawable.ic_next, stringResource(R.string.next_month), month < YearMonth.from(latest)) { turned++ }
        }
        MonthGrid(month, draft, today, pick)
    }

    val newYear = StartRules.nextNewYear(today)
    val quick = listOf(
        today to stringResource(R.string.from_today), today.plusDays(1) to stringResource(R.string.from_tomorrow), newYear to newYear.dayMonth(locale),
    ).distinctBy { it.first }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        quick.forEach { (date, name) ->
            val on = date == draft.start
            Tile(Tap.START_QUICK, on, 48, { pick(date) }) { FitText(name, 13, onTile(on), if (on) FontWeight.SemiBold else FontWeight.Medium, maxScale = 1.5f) }
        }
    }
    if (StartRules.canEndWithYear(draft.start)) {
        val yearEnd = LocalDate.of(draft.start.year, 12, 31)
        val choices = listOf(
            Triple(false, stringResource(R.string.full_365), draft.start.plusDays(364)),
            Triple(true, stringResource(R.string.this_year_only, draft.start.year.toString()), yearEnd),
        )
        choices.chunked(if (isTight()) 1 else 2).forEachIndexed { i, row ->
            Row(Modifier.fillMaxWidth().padding(top = if (i == 0) 12.dp else 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (yearOnly, name, end) ->
                    val on = draft.thisYearOnly == yearOnly
                    Tile(Tap.START_LENGTH, on, 72, { vm.setDraftLength(yearOnly) }) {
                        FitText(name, 15, onTile(on), FontWeight.Bold, Modifier.padding(horizontal = 4.dp))
                        FitText(stringResource(R.string.until_date, end.long(locale)), 12, if (on) palette.onChosenSoft else colors.onSurfaceVariant, FontWeight.Normal)
                    }
                }
            }
        }
    }
}

/** Always the same height: a month with six weeks gets lower rows. */
@Composable
private fun MonthGrid(month: YearMonth, draft: Draft, today: LocalDate, onPick: (LocalDate) -> Unit) {
    val locale = appLocale()
    val accent = accentOf(draft.start.month).color
    val lead = month.atDay(1).dayOfWeek.value - 1
    val weeks = (lead + month.lengthOfMonth() + 6) / 7
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        LocalTexts.current.getStringArray(R.array.weekdays).forEach {
            FitText(it, 13, colors.onSurfaceVariant, FontWeight.Medium, Modifier.weight(1f), TextAlign.Center, maxScale = 1.4f)
        }
    }
    Column(Modifier.fillMaxWidth().height(252.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (week in 0 until weeks) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (column in 0 until 7) {
                    val number = week * 7 + column - lead + 1
                    if (number !in 1..month.lengthOfMonth()) {
                        Spacer(Modifier.weight(1f))
                        continue
                    }
                    val date = month.atDay(number)
                    val chosen = date == draft.start
                    val inside = date > draft.start && date <= draft.end
                    val allowed = StartRules.allowed(date, today)
                    val back = when {
                        chosen -> palette.chosen
                        inside -> accent.copy(alpha = .22f)
                        allowed -> colors.onSurface.copy(alpha = .06f)
                        else -> Color.Transparent
                    }
                    val color = when {
                        chosen -> palette.onChosen ?: colors.onSurface
                        inside -> colors.onSurface
                        allowed -> colors.onSurface.copy(alpha = .65f)
                        else -> colors.onSurface.copy(alpha = .25f)
                    }
                    val spoken = date.long(locale)
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(back)
                            .choosable(Tap.START_DAY, chosen, allowed, Role.Button) { onPick(date) }.semantics { contentDescription = spoken },
                        contentAlignment = Alignment.Center,
                    ) { FitText(number.toString(), 15, color, if (chosen) FontWeight.Bold else FontWeight.Medium, maxScale = 1.4f) }
                }
            }
        }
    }
}

// Plan

private val PlanTiles = listOf(LIGHT_MAX to R.string.plan_light, BASE_MAX to R.string.plan_classic, DOUBLE_MAX to R.string.plan_double, null to R.string.plan_custom)

/** What a plan brings: for a new challenge the whole of it, for a running one the past stays as it is. */
fun planFigures(vm: AppViewModel, state: UiState, maxUnits: Int, changing: Boolean): PlanFigures {
    val running = state.challenge?.takeIf { changing }
    return running?.figuresAfter(running.indexOf(vm.today), maxUnits) ?: Challenge.figures(vm.draft.order, maxUnits, state.country.unitMinor)
}

fun planEnd(vm: AppViewModel, state: UiState, changing: Boolean): LocalDate = state.challenge?.takeIf { changing }?.end ?: vm.draft.end

/** One card shows what the chosen plan grows into, the tiles below switch it. */
@Composable
fun PlanScreen(vm: AppViewModel, state: UiState, changing: Boolean) {
    val money = state.money
    val locale = appLocale()
    val choice = vm.choice
    val maxUnits = choice.maxUnits(money) ?: BASE_MAX
    val accent = accentOfPlan(choice.standard)
    val f = planFigures(vm, state, maxUnits, changing)

    GlassCard {
        FitText(stringResource(PlanTiles.first { it.first == choice.standard }.second), 15, accent.color, FontWeight.SemiBold, maxScale = 1.6f)
        val total by rememberFollowingNumber(f.total, state.country.unitMinor)
        val widest = money.text(f.total)
        FittedNumber(
            money.text(total), widest, if (widest.length > 9) 36 else 52, 1.2f,
            Modifier.fillMaxWidth().height((60 * LocalDensity.current.fontScale.coerceIn(1f, 1.2f)).dp),
        )
        Text(stringResource(R.string.until_date, planEnd(vm, state, changing).long(locale)), color = colors.onSurfaceVariant, maxLines = 2)
        PlanCurve(maxUnits, accent.color)
        HorizontalDivider(Modifier.padding(top = 16.dp), color = colors.outlineVariant)
        val facts = listOf(R.string.smallest_day to money.text(f.min), R.string.biggest_day to money.text(f.max), R.string.per_month to money.rounded(f.monthly))
        if (isTight()) {
            Column(Modifier.padding(top = 12.dp)) {
                facts.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FitText(stringResource(label), 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f))
                        FitText(value, 15, colors.onSurface, FontWeight.Bold)
                    }
                }
            }
        } else {
            // One size for all three, also when a long currency needs smaller figures.
            val size = if (facts.sumOf { it.second.length } > 17) 14 else 20
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 12.dp)) {
                facts.forEachIndexed { i, (label, value) ->
                    if (i > 0) VerticalDivider(Modifier.fillMaxHeight(), color = colors.outlineVariant)
                    Column(Modifier.weight(if (i == 0) .9f else 1.1f).padding(start = if (i > 0) 12.dp else 0.dp, end = 4.dp)) {
                        FitText(stringResource(label), 13, colors.onSurfaceVariant, FontWeight.Normal)
                        Box(Modifier.heightIn(min = 26.dp), contentAlignment = Alignment.CenterStart) { FitText(value, size, colors.onSurface, FontWeight.Bold) }
                    }
                }
            }
        }
    }

    PlanTiles.chunked(if (isTight()) 2 else 4).forEachIndexed { i, row ->
        Row(Modifier.fillMaxWidth().padding(top = if (i == 0) 20.dp else 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { (units, name) ->
                val on = choice.standard == units
                val most = (units ?: choice.customUnits(money))?.let { money.units(it.toLong()) }
                Tile(Tap.PLAN_CHOICE, on, 76, { if (units == null) vm.panel = Panel.CustomPlan else vm.choice = choice.copy(standard = units) }, raised = true) {
                    FitText(stringResource(name), 14, onTile(on, accentOfPlan(units).color), if (on) FontWeight.Bold else FontWeight.SemiBold, maxScale = 1.4f)
                    val color = if (on) palette.onChosenSoft else colors.onSurfaceVariant
                    if (most == null) AppIcon(R.drawable.ic_edit, size = 18, tint = color)
                    else FitText(if (most.length > 7) most else stringResource(R.string.up_to, most), 12, color, if (on) FontWeight.SemiBold else FontWeight.Normal, maxScale = 1.4f)
                }
            }
        }
    }

    if (!changing) {
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp).flatBox(RoundedCornerShape(20.dp))
                .tappable(Tap.START_DATE) { vm.open(Screen.START) }.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconTile(R.drawable.ic_today, Accent.ORANGE)
            Column(Modifier.weight(1f)) {
                Muted(stringResource(R.string.starts))
                Text(vm.draft.start.long(locale), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            AppIcon(R.drawable.ic_next, size = 20, tint = colors.onSurfaceVariant)
        }
    }
}

/** How the savings grow over the year. The other plans are dotted, so that the plans can be compared. */
@Composable
private fun PlanCurve(maxUnits: Int, color: Color) {
    val top = maxOf(DOUBLE_MAX, maxUnits).toFloat()
    val end = rememberFollowing(maxUnits / top)
    val white = colors.onSurface
    // Lower on a short screen, so that the plans below stay in sight.
    Canvas(Modifier.fillMaxWidth().padding(top = 16.dp).height(if (isShort()) 84.dp else 132.dp)) {
        val bottom = size.height - 2.dp.toPx()
        val width = size.width - 4.dp.toPx()
        fun curve(part: Float) = Path().apply {
            val high = part * (bottom - 11.dp.toPx())
            moveTo(0f, bottom)
            cubicTo(width * .4f, bottom - high * .38f, width * .7f, bottom - high * .72f, width, bottom - high)
        }
        listOf(LIGHT_MAX, BASE_MAX, DOUBLE_MAX).filter { it != maxUnits }.forEach {
            drawPath(curve(it / top), white.copy(alpha = .2f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx()))))
        }
        val line = curve(end.value)
        val area = Path().apply { addPath(line); lineTo(width, bottom); lineTo(0f, bottom); close() }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = .4f), color.copy(alpha = 0f)), 0f, bottom))
        drawPath(line, color, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
        val dot = Offset(width, bottom - end.value * (bottom - 11.dp.toPx()))
        drawCircle(color.copy(alpha = .35f), 8.dp.toPx(), dot)
        drawCircle(white, 6.dp.toPx(), dot)
    }
}
