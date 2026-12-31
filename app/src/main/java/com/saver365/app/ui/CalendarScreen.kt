package com.saver365.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.saver365.app.logic.Stats
import java.time.DayOfWeek
import java.time.format.TextStyle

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
            FitText(it.getDisplayName(TextStyle.SHORT_STANDALONE, locale), 13, colors.onSurfaceVariant, FontWeight.Normal, Modifier.weight(1f).padding(horizontal = 1.dp), TextAlign.Center, maxScale = 1.2f)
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
    FlowRow(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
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
        FitText(date, 13, color, FontWeight.Normal)
        if (value != null) {
            FitText(value, 13, color, FontWeight.SemiBold, Modifier.padding(horizontal = 2.dp))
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
