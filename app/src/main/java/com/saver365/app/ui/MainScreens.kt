package com.saver365.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Stats
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
fun TodayScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val c = stats.challenge
    val money = state.money
    val i = stats.today
    val locale = appLocale()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Outlined(corner = 16, tinted = true) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Muted(stringResource(R.string.total_saved))
                    Muted(percentText(stats.progress))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    CountedTotal(stats.saved, money)
                    Muted(stringResource(R.string.of_total, money.text(stats.total)))
                }
                Bar(stats.progress, Modifier.padding(top = 8.dp))
            }
        }

        if (i < 0) {
            CenterNote(stringResource(R.string.starts_on, c.start.long(locale)), null)
        } else if (i >= c.length) {
            CenterNote(
                stringResource(R.string.challenge_over),
                stringResource(R.string.challenge_over_text, c.length.toString(), stats.savedIndices.size.toString()),
            )
            PrimaryButton(stringResource(R.string.new_challenge)) { vm.prepareNewChallenge() }
        } else {
            val day = c.days[i]
            val amount = money.text(c.amountAt(i))
            if (day.opened || day.saved) {
                val date = Engine.dateOf(day.number, c.length)
                PageTurn(vm, cover = { ClosedDay(null) }) {
                    DayCard(date.monthName(locale), accentOf(date.month)) {
                        Text(date.dayOfMonth.toString(), fontSize = 60.sp, lineHeight = 66.sp, fontWeight = FontWeight.Bold)
                        Muted(stringResource(R.string.day_of_year, day.number.toString()))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (day.saved) SavedTick(vm)
                            Text(
                                stringResource(if (day.saved) R.string.amount_saved else R.string.save_amount, amount),
                                Modifier.weight(1f, fill = false),
                                fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.primary, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                if (day.saved) {
                    SecondaryButton(stringResource(R.string.undo), icon = R.drawable.ic_undo) { vm.removeDay(i) }
                } else {
                    PlacePicker(state, vm::setPlace)
                    val left = vm.swapsLeft(state.settings)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(stringResource(R.string.confirm_saved, amount), Modifier.weight(1.6f)) { vm.saveDay(i) }
                        SecondaryButton(
                            stringResource(R.string.smaller) + " ($left)", Modifier.weight(1f),
                            enabled = left > 0 && c.smallerDays(i).isNotEmpty(),
                        ) { vm.swapToday() }
                    }
                    Muted(stringResource(R.string.smaller_hint, left.toString()))
                }
            } else {
                ClosedDay(vm::openToday)
            }
        }

        if (stats.pending.isNotEmpty()) {
            LinkRow(
                stringResource(R.string.days_pending, stats.pending.size.toString()), value = money.text(stats.pendingAmount),
                leading = { IconTile(R.drawable.ic_schedule, Accent.ORANGE) },
            ) { vm.openTab(Screen.CALENDAR) }
        }
    }
}

@Composable
private fun CenterNote(title: String, text: String?) {
    Outlined(corner = 16) {
        Column(
            Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            if (text != null) Muted(text, align = TextAlign.Center)
        }
    }
}

/** Today before it is opened. */
@Composable
private fun ClosedDay(onOpen: (() -> Unit)?) {
    DayCard(stringResource(R.string.todays_day), Accent.GREEN, onOpen) {
        AppIcon(R.drawable.ic_tap, Modifier.padding(top = 10.dp), size = 48, tint = colors.primary)
        Text(stringResource(R.string.tap_to_open), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
    }
}

/** Looks like a page of a tear-off calendar. */
@Composable
private fun DayCard(header: String, accent: Accent, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val tap = if (onClick != null) Modifier.clip(shape).clickable(role = Role.Button, onClick = onClick) else Modifier
    Outlined(Modifier.background(colors.background, shape).then(tap), corner = 16) {
        Text(
            header, Modifier.fillMaxWidth().background(accent.tint(.15f)).padding(8.dp), color = accent.color,
            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
        )
        HorizontalDivider(color = colors.outlineVariant)
        Column(
            // The same height open and closed, so nothing jumps when the page turns.
            Modifier.fillMaxWidth().heightIn(min = 146.dp).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) { content() }
    }
}

@Composable
fun CalendarScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val c = stats.challenge
    val locale = appLocale()
    val month = c.start.withDayOfMonth(1).plusMonths(vm.monthOffset.toLong())
    val lastOffset = (c.end.year - c.start.year) * 12 + c.end.monthValue - c.start.monthValue

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(R.drawable.ic_prev, stringResource(R.string.previous_month), vm.monthOffset > 0) { vm.monthOffset-- }
        Text(
            "${month.monthName(locale)} ${month.year}", Modifier.weight(1f),
            fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        RoundIcon(R.drawable.ic_next, stringResource(R.string.next_month), vm.monthOffset < lastOffset) { vm.monthOffset++ }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        DayOfWeek.entries.forEach {
            Text(
                it.getDisplayName(TextStyle.SHORT_STANDALONE, locale), Modifier.weight(1f),
                fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1,
            )
        }
    }
    val monthTotal = (0 until month.lengthOfMonth()).sumOf { offset ->
        val index = c.indexOf(month.plusDays(offset.toLong()))
        if (c.days.getOrNull(index)?.saved == true) c.amountAt(index) else 0L
    }
    val blanks = month.dayOfWeek.value - 1
    val cells = List<Int?>(blanks) { null } + (1..month.lengthOfMonth()).toList()
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(7) { column ->
                    val date = week.getOrNull(column)
                    if (date == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val index = c.indexOf(month.withDayOfMonth(date))
                        val day = c.days.getOrNull(index)
                        val known = day != null && (index < stats.today || day.opened || day.saved)
                        DayCell(
                            date.toString(), if (day == null) null else if (known) state.money.number(c.amountAt(index)) else "?",
                            saved = day?.saved == true, pending = day != null && index < stats.today && !day.saved, isToday = index == stats.today && day != null,
                            status = if (!known) null else stringResource(if (day.saved) R.string.status_saved else R.string.status_pending),
                            modifier = Modifier.weight(1f), onClick = if (known) ({ vm.panel = Panel.DayInfo(index) }) else null,
                        )
                    }
                }
            }
        }
    }
    Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Legend(stringResource(R.string.status_saved), Modifier.background(colors.primary, RoundedCornerShape(4.dp)))
        Legend(stringResource(R.string.status_pending), Modifier.border(1.dp, Accent.ORANGE.color, RoundedCornerShape(4.dp)))
        Legend(stringResource(R.string.today), Modifier.border(2.dp, colors.primary, RoundedCornerShape(4.dp)))
    }
    Text(stringResource(R.string.month_total, state.money.text(monthTotal)), fontWeight = FontWeight.SemiBold)
}

@Composable
private fun DayCell(
    date: String, value: String?, saved: Boolean, pending: Boolean, isToday: Boolean, status: String?,
    modifier: Modifier, onClick: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(8.dp)
    val look = when {
        saved -> Modifier.background(colors.primary, shape)
        isToday -> Modifier.border(2.dp, colors.primary, shape)
        pending -> Modifier.background(Accent.ORANGE.tint(.09f), shape).border(1.dp, Accent.ORANGE.color, shape)
        else -> Modifier.background(colors.surfaceVariant, shape)
    }
    val color = when {
        saved -> colors.onPrimary
        pending -> Accent.ORANGE.color
        onClick == null && !isToday -> colors.onSurfaceVariant
        else -> colors.onSurface
    }
    val spoken = listOfNotNull(date, value.takeIf { status != null }, status).joinToString(", ")
    Column(
        modifier.clip(shape).then(look)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 48.dp).clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(date, fontSize = 13.sp, lineHeight = 16.sp, color = color)
        if (value != null) {
            Text(
                value, lineHeight = 16.sp, fontSize = if (value.length > 5) 10.sp else 13.sp,
                fontWeight = FontWeight.SemiBold, color = color, maxLines = 1, softWrap = false,
            )
        }
    }
}

@Composable
private fun Legend(text: String, mark: Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(13.dp).then(mark))
        Text(text, fontSize = 13.sp)
    }
}
