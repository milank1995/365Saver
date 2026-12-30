package com.saver365.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.CUSTOM_MAX
import com.saver365.app.logic.CUSTOM_MIN
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Country
import com.saver365.app.logic.DOUBLE_MAX
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.PlanFigures
import com.saver365.app.withLanguage
import java.time.LocalDate

private val Languages = listOf("en" to "English", "hi" to "हिन्दी", "hi-Latn" to "Hinglish")

@Composable
fun currentLanguage(): String {
    val locale = textLocale()
    return when {
        locale.language != "hi" -> "en"
        locale.script == "Latn" -> "hi-Latn"
        else -> "hi"
    }
}

fun languageName(tag: String): String = Languages.first { it.first == tag }.second

@Composable
fun LanguageScreen(state: UiState, firstStart: Boolean, onSelect: (String) -> Unit, onCountry: () -> Unit) {
    val current = currentLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Languages.forEach { (tag, name) ->
            ChoiceRow(name, tag == current) { onSelect(tag) }
        }
    }
    if (firstStart) {
        SectionTitle(stringResource(R.string.country))
        LinkRow(
            state.country.displayName(appLocale()),
            leading = { SymbolBadge(state.country.symbol) }, onClick = onCountry,
        )
    }
}

@Composable
fun CountryScreen(state: UiState, phoneCountry: String, onSelect: (Country) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val locale = appLocale()
    val found = AppViewModel.allCountries(phoneCountry).filter {
        val text = "${it.name} ${it.displayName(locale)} ${it.code} ${it.symbol}"
        text.contains(query.trim(), ignoreCase = true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp),
            placeholder = { Text(stringResource(R.string.country_search)) },
            leadingIcon = { AppIcon(R.drawable.ic_search, tint = colors.onSurfaceVariant) },
        )
        found.forEach { country ->
            ChoiceRow(
                country.displayName(locale), country.code == state.country.code,
                subtitle = if (country.code == phoneCountry) stringResource(R.string.country_detected) else null,
                leading = { SymbolBadge(country.symbol) },
            ) { onSelect(country) }
        }
        if (found.isEmpty()) Text(stringResource(R.string.country_none))
    }
}

@Composable
fun StartDateScreen(vm: AppViewModel) {
    val locale = appLocale()
    val draft = vm.draft
    var picking by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LinkRow(
            draft.start.long(locale), subtitle = stringResource(R.string.start_date),
            leading = { AppIcon(R.drawable.ic_calendar, tint = colors.primary) },
        ) { picking = true }

        val yearEnd = LocalDate.of(draft.start.year, 12, 31)
        val untilYearEnd = stringResource(R.string.date_range, draft.start.long(locale), yearEnd.long(locale))
        if (draft.start.dayOfYear == 1) {
            ChoiceRow(stringResource(R.string.whole_year, draft.start.year.toString()), true, subtitle = untilYearEnd) {}
        } else {
            ChoiceRow(
                stringResource(R.string.full_365), !draft.thisYearOnly,
                subtitle = stringResource(R.string.date_range, draft.start.long(locale), draft.start.plusDays(364).long(locale)),
            ) { vm.setDraftLength(false) }
            val days = yearEnd.dayOfYear - draft.start.dayOfYear + 1
            ChoiceRow(
                stringResource(R.string.this_year_only, draft.start.year.toString()) + ", " + countResource(R.plurals.days_count, days),
                draft.thisYearOnly, subtitle = untilYearEnd,
            ) { vm.setDraftLength(true) }
        }
    }

    if (picking) StartDatePicker(vm, onClose = { picking = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartDatePicker(vm: AppViewModel, onClose: () -> Unit) {
    val dayMillis = 86_400_000L
    val first = vm.today.minusDays(31).toEpochDay()
    val last = vm.today.plusDays(366).toEpochDay()
    // The library names months and weekdays by LocalConfiguration, and a dialog window resets that to Android's own.
    val inAppLocale = LocalConfiguration.current.withLanguage(appLocale().toLanguageTag())
    CompositionLocalProvider(LocalConfiguration provides inAppLocale) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = vm.draft.start.toEpochDay() * dayMillis,
            selectableDates = remember(first, last) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = Math.floorDiv(utcTimeMillis, dayMillis) in first..last
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = onClose,
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { vm.setDraftStart(LocalDate.ofEpochDay(Math.floorDiv(it, dayMillis))) }
                    onClose()
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
        ) {
            CompositionLocalProvider(LocalConfiguration provides inAppLocale) {
                // The library has no Hinglish texts, so the title is the app's own.
                DatePicker(picker, title = { Text(stringResource(R.string.start_date), Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) })
            }
        }
    }
}

/** Plan cards, used for a new challenge and for changing the plan later. */
@Composable
fun PlanScreen(vm: AppViewModel, state: UiState, changing: Boolean) {
    val challenge = state.challenge
    val today = challenge?.indexOf(vm.today) ?: 0
    fun figures(maxUnits: Int): PlanFigures =
        if (changing && challenge != null) challenge.figuresAfter(today, maxUnits)
        else Challenge.figures(vm.draft.order, maxUnits, state.country.unitMinor)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(LIGHT_MAX to R.string.plan_light, BASE_MAX to R.string.plan_classic, DOUBLE_MAX to R.string.plan_double).forEach { (units, name) ->
            PlanCard(
                stringResource(name), vm.choice.standard == units, units == BASE_MAX, accentOfPlan(units), figures(units), state,
                onSelect = { vm.choice = PlanChoice(units, vm.choice.typed) },
                onInfo = { vm.panel = Panel.PlanInfo(name, units) },
            )
        }
        val custom = vm.choice.standard == null
        val customUnits = PlanChoice(null, vm.choice.typed).maxUnits(state.money)
        PlanCard(
            stringResource(R.string.plan_custom), custom, false, accentOfPlan(null), if (custom) customUnits?.let { figures(it) } else null, state,
            onSelect = { vm.choice = PlanChoice(null, vm.choice.typed) },
            onInfo = customUnits?.let { { vm.panel = Panel.PlanInfo(R.string.plan_custom, it) } },
        ) {
            if (custom) {
                OutlinedTextField(
                    vm.choice.typed, { vm.choice = PlanChoice(null, it.take(9)) },
                    Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp), singleLine = true, shape = RoundedCornerShape(12.dp),
                    prefix = { Text(state.country.symbol + " ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = {
                        Text(stringResource(R.string.amount_range, state.money.units(CUSTOM_MIN.toLong()), state.money.units(CUSTOM_MAX.toLong())))
                    },
                )
            }
        }
        if (!changing) {
            val locale = appLocale()
            LinkRow(
                vm.draft.start.long(locale), subtitle = stringResource(R.string.until_date, vm.draft.end.long(locale)),
                leading = { AppIcon(R.drawable.ic_calendar, tint = colors.primary) },
            ) { vm.open(Screen.START) }
        }
    }
}

@Composable
private fun PlanCard(
    name: String, selected: Boolean, isDefault: Boolean, accent: Accent, figures: PlanFigures?, state: UiState,
    onSelect: () -> Unit, onInfo: (() -> Unit)?, extra: @Composable () -> Unit = {},
) {
    Outlined(selected = selected, accent = accent, tinted = selected) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).selectable(selected, role = Role.RadioButton, onClick = onSelect).heightIn(min = 52.dp).padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected, onClick = null, colors = RadioButtonDefaults.colors(accent.color, accent.color.copy(alpha = .6f)))
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    if (isDefault) Tag(stringResource(R.string.default_tag), accent = accent)
                }
            }
            Box(
                Modifier.size(52.dp).clip(CircleShape).clickable(enabled = onInfo != null, role = Role.Button) { onInfo?.invoke() },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    R.drawable.ic_info, size = 22, label = name + ", " + stringResource(R.string.details),
                    tint = if (onInfo != null) colors.onSurfaceVariant else colors.outlineVariant,
                )
            }
        }
        extra()
        if (figures != null && isTight()) {
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                FigureLine(stringResource(R.string.min_per_day), state.money.text(figures.min))
                FigureLine(stringResource(R.string.max_per_day), state.money.text(figures.max))
                FigureLine(stringResource(R.string.total), state.money.text(figures.total), if (selected) accent.color else null)
            }
        } else if (figures != null) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                Figure(stringResource(R.string.min_per_day), state.money.text(figures.min), Modifier.weight(1f))
                VerticalDivider(Modifier.fillMaxHeight(), color = colors.outlineVariant)
                Figure(stringResource(R.string.max_per_day), state.money.text(figures.max), Modifier.weight(1.1f).padding(start = 10.dp))
                VerticalDivider(Modifier.fillMaxHeight(), color = colors.outlineVariant)
                Figure(stringResource(R.string.total), state.money.text(figures.total), Modifier.weight(1.3f).padding(start = 10.dp), if (selected) accent.color else null)
            }
        }
    }
}

@Composable
private fun FigureLine(label: String, value: String, strong: Color? = null) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = colors.onSurfaceVariant)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = strong ?: colors.onSurface)
    }
}

@Composable
private fun Figure(label: String, value: String, modifier: Modifier, strong: Color? = null) {
    Column(modifier) {
        FitText(label, 13, colors.onSurfaceVariant, FontWeight.Normal)
        FitText(value, if (value.length > 10) 14 else 16, strong ?: colors.onSurface, FontWeight.SemiBold)
    }
}
