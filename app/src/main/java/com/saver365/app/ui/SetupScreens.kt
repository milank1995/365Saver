package com.saver365.app.ui

import com.saver365.app.logic.Money
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.border
import com.saver365.app.logic.Engine
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
private fun RowScope.Tile(button: Tap, selected: Boolean, height: Int, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Column(
        Modifier.weight(1f).height((height * scale).dp).then(if (selected) Modifier.clip(shape).background(palette.chosen) else Modifier.flatBox(shape))
            .choosable(button, selected, onClick = onClick).padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) { content() }
}

/** The colour of a text on a tile. */
@Composable
private fun onTile(chosen: Boolean, color: Color = colors.onSurface): Color = palette.onChosen?.takeIf { chosen } ?: color

@Composable
fun LanguageTiles(phoneCountry: String, onSelect: (String) -> Unit) {
    val current = currentLanguage()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        (if (phoneCountry == "IN") listOf(Hindi, English, Hinglish) else listOf(English, Hindi, Hinglish)).forEach { language ->
            val on = language.tag == current
            Tile(Tap.LANGUAGE_CHOICE, on, 80, { onSelect(language.tag) }) {
                FitText(language.sign, 26, if (on) palette.onChosenSoft else language.accent.color, FontWeight.Bold, maxScale = 1.4f)
                FitText(language.name, 13, onTile(on), if (on) FontWeight.SemiBold else FontWeight.Medium, maxScale = 1.5f)
            }
        }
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

private val Plans = listOf(LIGHT_MAX to R.string.plan_light, BASE_MAX to R.string.plan_classic, DOUBLE_MAX to R.string.plan_double)

/** What a plan brings: for a new challenge the whole of it, for a running one the past stays as it is. */
fun planFigures(vm: AppViewModel, state: UiState, maxUnits: Int, changing: Boolean): PlanFigures {
    val running = state.challenge?.takeIf { changing }
    return running?.figuresAfter(running.indexOf(vm.today), maxUnits) ?: Challenge.figures(vm.draft.order, maxUnits, state.country.unitMinor)
}

fun planEnd(vm: AppViewModel, state: UiState, changing: Boolean): LocalDate = state.challenge?.takeIf { changing }?.end ?: vm.draft.end

/** An average does not have to be exact: 5566 becomes 5600. */
fun twoDigits(minor: Long): Long {
    var step = 1L
    while (minor / step >= 100) step *= 10
    return (minor + step / 2) / step * step
}

/** The chosen plan on one large card, the four plans as boxes below it. The same page sets up a challenge and changes a running one. */
@Composable
fun PlanScreen(vm: AppViewModel, state: UiState, changing: Boolean) {
    val money = state.money
    val locale = appLocale()
    val choice = vm.choice
    val own = choice.customUnits(money)
    val end = planEnd(vm, state, changing)
    val untilWhen = when {
        changing -> stringResource(R.string.until_date, end.long(locale))
        vm.draft.order.size >= BASE_MAX -> stringResource(R.string.one_year)
        else -> stringResource(R.string.until_date, end.dayMonth(locale))
    }
    val offers = (Plans + listOfNotNull(own?.let { it to R.string.own_plan })).map { (units, name) ->
        Offer(
            units, stringResource(name), stringResource(R.string.range_a_day, money.units(Engine.amount(1, units)), money.units(units.toLong())),
            planFigures(vm, state, units, changing),
        )
    }
    val shown = if (choice.standard == null) offers.last() else offers.first { it.units == choice.standard }
    PlanCard(money, shown, untilWhen, offers, onChange = if (choice.standard == null) ({ vm.panel = Panel.CustomPlan }) else null)

    val boxes = Plans.map { (units, name) ->
        @Composable { modifier: Modifier ->
            val month = money.text(twoDigits(offers.first { it.units == units }.figures.monthly))
            PlanBox(choice.standard == units, stringResource(name), month, stringResource(R.string.each_month), false, modifier) { vm.choice = choice.copy(standard = units) }
        }
    } + @Composable { modifier: Modifier ->
        if (own == null) PlanBox(false, stringResource(R.string.own_plan), stringResource(R.string.choose_yourself), stringResource(R.string.your_amount), true, modifier) { vm.panel = Panel.CustomPlan }
        else PlanBox(
            choice.standard == null, stringResource(R.string.own_plan), money.text(twoDigits(offers.last().figures.monthly)), stringResource(R.string.each_month), false, modifier,
        ) { vm.choice = choice.copy(standard = null) }
    }
    boxes.chunked(2).forEach { (left, right) -> ButtonPair(Modifier.padding(top = 12.dp), gap = 12, first = left, second = right) }

    if (changing) {
        Text(
            stringResource(R.string.past_stays), Modifier.fillMaxWidth().padding(top = 20.dp), color = colors.onSurfaceVariant,
            fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center,
        )
        return
    }
    val start = vm.draft.start
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().flatBox(RoundedCornerShape(20.dp)).tappable(Tap.START_DATE) { vm.open(Screen.START) }
            .heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(R.drawable.ic_today, tint = Accent.ORANGE.color)
        FitText(stringResource(R.string.starts), 16, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f))
        FitText(
            if (start == vm.today) stringResource(R.string.from_today) else start.dayMonth(locale), 16, colors.onSurface, FontWeight.Bold,
            Modifier.weight(1.4f), TextAlign.End,
        )
        AppIcon(R.drawable.ic_edit, size = 20, tint = colors.onSurfaceVariant)
    }
}

private class Offer(val units: Int, val name: String, val range: String, val figures: PlanFigures)

/** What a month costs is the first question, so it is by far the largest figure. All [offers] get the same height: nothing moves when another one is chosen. */
@Composable
private fun PlanCard(money: Money, shown: Offer, untilWhen: String, offers: List<Offer>, onChange: (() -> Unit)?) = GlassCard {
    val font = LocalDensity.current.fontScale
    Row(
        Modifier.fillMaxWidth().height((40 * font.coerceIn(1f, 1.6f)).dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FitText(shown.name, 21, colors.onSurface, FontWeight.Bold, Modifier.weight(1f), maxScale = 1.6f)
        if (onChange != null) CornerButton(Tap.PLAN_EDIT, stringResource(R.string.change_it), R.drawable.ic_edit, onClick = onChange)
    }
    FitText(stringResource(R.string.month_about), 16, colors.onSurfaceVariant, FontWeight.Normal, Modifier.padding(top = 10.dp))
    val month = money.text(twoDigits(shown.figures.monthly))
    Box(Modifier.fillMaxWidth().height((72 * font.coerceIn(1f, 1.25f)).dp), contentAlignment = Alignment.CenterStart) { FittedNumber(month, month, 60, 1.25f) }
    HorizontalDivider(Modifier.padding(top = 12.dp, bottom = 12.dp), color = colors.outlineVariant)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Counted roughly, for the longest plan, so that every plan has its texts in the same place.
        val widest = offers.maxOf { (it.range.length + untilWhen.length) * 7.4f + money.text(it.figures.total).length * 12f + 22f }
        val total = money.text(shown.figures.total)
        val line = (30 * font.coerceIn(1f, 2f)).dp
        if (widest * font > maxWidth.value) {
            Column {
                Box(Modifier.height(line), contentAlignment = Alignment.CenterStart) { FitText(shown.range, 14, colors.onSurfaceVariant, FontWeight.Normal) }
                Total(untilWhen, total, Modifier.fillMaxWidth().height(line), Arrangement.SpaceBetween)
            }
        } else {
            Row(Modifier.fillMaxWidth().height(line), verticalAlignment = Alignment.CenterVertically) {
                FitText(shown.range, 14, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f))
                Total(untilWhen, total, Modifier, Arrangement.End)
            }
        }
    }
}

@Composable
private fun Total(untilWhen: String, total: String, modifier: Modifier, arrangement: Arrangement.Horizontal) =
    Row(modifier, horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically) {
        FitText(untilWhen, 14, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f, fill = false).padding(end = 8.dp))
        FitText(total, 20, colors.onSurface, FontWeight.Bold, maxScale = 1.6f)
    }

/** One of the four plans. TalkBack reads it as one choice. [empty] is the own plan before it has an amount. */
@Composable
private fun PlanBox(on: Boolean, name: String, amount: String, below: String, empty: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val font = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Column(
        modifier.fillMaxWidth().height((106 * font).dp).flatBox(shape).then(if (on) Modifier.border(2.5.dp, colors.primary, shape) else Modifier)
            .choosable(Tap.PLAN_CHOICE, on, role = if (empty) Role.Button else Role.RadioButton, onClick = onClick).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FitText(name, 15, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f), maxScale = 1.6f)
            // The place of the tick is kept, so that nothing moves.
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (on) AppIcon(R.drawable.ic_check_circle, size = 24, tint = colors.primary) else if (empty) AppIcon(R.drawable.ic_edit, size = 20, tint = Accent.VIOLET.color)
            }
        }
        FitText(amount, 22, colors.onSurface, FontWeight.Bold, maxScale = 1.6f)
        FitText(below, 14, colors.onSurfaceVariant, FontWeight.Normal, maxScale = 1.6f)
    }
}
