package com.saver365.app.ui

import com.saver365.app.logic.Place
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.BoxWithConstraints
import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.data.ThemeMode
import com.saver365.app.logic.Engine
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.Stats
import com.saver365.app.logic.nextAmount
import com.saver365.app.reminder.Reminder
import java.util.Locale
import android.provider.Settings as SystemSettings

fun timeText(minuteOfDay: Int): String {
    val hour = minuteOfDay / 60
    return String.format(Locale.ENGLISH, "%d:%02d %s", if (hour % 12 == 0) 12 else hour % 12, minuteOfDay % 60, if (hour < 12) "AM" else "PM")
}

/** One day of the calendar as a coloured leaf. */
@Composable
fun DayPanel(vm: AppViewModel, state: UiState, stats: Stats, index: Int) {
    val c = stats.challenge
    val day = c.days[index]
    val place = day.place
    val accent = accentOf(Engine.dateOf(day.number, c.length).month)
    val amount = state.money.text(c.amountAt(index))
    Text(
        c.dateAt(index).long(appLocale()), Modifier.fillMaxWidth().padding(start = 40.dp, end = 40.dp, top = 4.dp, bottom = 20.dp),
        fontSize = 17.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
    )
    Column(
        Modifier.fillMaxWidth().padding(bottom = 16.dp).background(accent.tint(.14f), RoundedCornerShape(24.dp)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FittedNumber(amount, amount, 56, 1.3f)
        if (day.ownMinor != null) Muted(stringResource(R.string.card_said, state.money.text(c.cardAt(index))), Modifier.padding(top = 2.dp), TextAlign.Center)
        val status = if (place != null) Accent.GREEN else Accent.ORANGE
        Row(
            Modifier.padding(top = 12.dp).background(colors.surface, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppIcon(if (place != null) R.drawable.ic_check_circle else R.drawable.ic_schedule, size = 18, tint = status.color)
            val text = if (place != null) stringResource(R.string.saved_in, placeName(place)) else stringResource(R.string.status_pending)
            Text(text, color = status.color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (place != null) {
        SecondaryButton(Tap.REMOVE, stringResource(R.string.remove), icon = R.drawable.ic_undo) { vm.panel = Panel.RemoveDay(index) }
    } else {
        PlacePicker(state, vm::setPlace)
        PrimaryButton(Tap.SAVE, stringResource(R.string.confirm_saved, amount), Modifier.padding(top = 12.dp)) { vm.saveDay(index) }
        SecondaryButton(Tap.CHANGE_AMOUNT, stringResource(R.string.change_amount), Modifier.padding(top = 4.dp), icon = R.drawable.ic_edit) { vm.panel = Panel.ChangeAmount(index) }
    }
}

/** What was really saved, when it was not the amount of the card. */
@Composable
fun ChangeAmountPanel(vm: AppViewModel, state: UiState, stats: Stats, index: Int) {
    val c = stats.challenge
    val money = state.money
    val card = c.cardAt(index)
    var typed by rememberSaveable { mutableStateOf(money.input(card)) }
    // A very large amount is asked about once.
    var asked by rememberSaveable { mutableStateOf(false) }
    val amount = money.parse(typed)?.takeIf { it >= c.unitMinor }
    val change = { text: String -> typed = text; asked = false }
    val step = { up: Boolean -> change(money.input(nextAmount(money.parse(typed) ?: 0L, up, c.unitMinor))) }

    SheetTitle(stringResource(if (index == stats.today) R.string.saved_how_much_today else R.string.saved_how_much))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StepButton(Tap.AMOUNT_LESS, R.drawable.ic_remove, stringResource(R.string.less)) { step(false) }
        BoxWithConstraints(Modifier.weight(1f)) {
            val room = maxWidth
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AmountInput(state.country.symbol, typed, stringResource(R.string.amount_with_symbol, state.country.symbol), typeNow = false, room = room, onType = change)
                Box(Modifier.fillMaxWidth(.85f).height(3.dp).background(colors.primary, CircleShape))
            }
        }
        StepButton(Tap.AMOUNT_MORE, R.drawable.ic_add, stringResource(R.string.more)) { step(true) }
    }
    Box(Modifier.padding(top = 12.dp)) {
        if (asked && amount != null) LiveLine(stringResource(R.string.amount_right, money.text(amount)), money.text(amount), wrong = true)
        else LiveLine(stringResource(R.string.card_said, money.text(card)))
    }
    PrimaryButton(Tap.SAVE, stringResource(R.string.confirm_saved, if (amount != null) money.text(amount) else money.text(0)), enabled = amount != null, icon = R.drawable.ic_check) {
        if (amount != null) { if (c.isLarge(index, amount) && !asked) asked = true else vm.saveDay(index, amount) }
    }
}

@Composable
private fun StepButton(button: Tap, @DrawableRes icon: Int, label: String, onStep: () -> Unit) = Box(
    Modifier.size(64.dp).clip(CircleShape).background(colors.surfaceVariant).repeatable(button, onStep), contentAlignment = Alignment.Center,
) { AppIcon(icon, size = 28, label = label) }

/** Money put aside or taken out besides the days. */
@Composable
fun EntryPanel(vm: AppViewModel, state: UiState, stats: Stats, withdraw: Boolean) {
    val money = state.money
    var typed by rememberSaveable { mutableStateOf("") }
    val amount = money.parse(typed)
    val place = state.settings.place
    val balance = maxOf(0L, stats.challenge.balances()[place] ?: 0L)
    val tooMuch = withdraw && amount != null && amount > balance
    PanelHead(
        if (withdraw) R.drawable.ic_remove else R.drawable.ic_add, if (withdraw) Accent.ORANGE else Accent.GREEN,
        stringResource(if (withdraw) R.string.withdrawal else R.string.extra_saving), small = true,
    )
    AmountInput(state.country.symbol, typed, stringResource(R.string.amount_with_symbol, state.country.symbol)) { typed = it }
    val now = money.text(stats.saved)
    when {
        withdraw && (amount == null || tooMuch) ->
            LiveLine(stringResource(R.string.balance_in_place, placeName(place), money.text(balance)), money.text(balance), wrong = tooMuch)
        amount == null -> LiveLine(stringResource(R.string.total_saved) + " " + now)
        else -> {
            val after = money.text(maxOf(0L, stats.saved + if (withdraw) -amount else amount))
            LiveLine("$now → $after", after)
        }
    }
    QuickAmounts(state, listOf(100L, 500L, 1000L, 2000L).map { it * state.country.unitMinor }, typed) { typed = it }
    PlacePicker(state, vm::setPlace)
    PrimaryButton(
        Tap.SAVE, stringResource(if (withdraw) R.string.withdraw else R.string.add), Modifier.padding(top = 16.dp), enabled = amount != null && !tooMuch,
    ) { vm.addEntry(typed, withdraw) }
}

/** After the very first saving only one question. Opened from Settings there is also what only matters there. */
@Composable
fun ColumnScope.ReminderPanel(vm: AppViewModel, state: UiState) {
    val context = LocalContext.current
    val inSettings = vm.screen == Screen.SETTINGS
    var minute by rememberSaveable { mutableIntStateOf(state.settings.reminderMinute) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) vm.setReminder(minute, timeText(minute)) else vm.reminderDenied()
    }
    PanelHead(R.drawable.ic_notifications, Accent.ORANGE, stringResource(R.string.reminder_question))
    val time = timeText(minute)
    val spoken = stringResource(R.string.change_time, time)
    Row(
        Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(24.dp)).background(colors.surfaceVariant)
            .tappable(Tap.REMINDER_OWN_TIME) { TimePickerDialog(context, { _, h, m -> minute = h * 60 + m }, minute / 60, minute % 60, false).show() }
            .clearAndSetSemantics { contentDescription = spoken; role = Role.Button }.padding(horizontal = 26.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FitText(time, 36, colors.onSurface, FontWeight.Bold, Modifier.weight(1f, fill = false), maxScale = 1.5f)
        AppIcon(R.drawable.ic_edit, size = 22, tint = Accent.GREEN.color)
    }
    PrimaryButton(Tap.REMINDER_START, stringResource(R.string.reminder_start), Modifier.padding(top = 28.dp)) {
        if (Build.VERSION.SDK_INT >= 33 && !Reminder.hasPermission(context)) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.setReminder(minute, timeText(minute))
    }
    if (inSettings && state.settings.reminderOn) SecondaryButton(Tap.REMINDER_STOP, stringResource(R.string.turn_off), Modifier.padding(top = 4.dp)) { vm.stopReminder() }
    else SecondaryButton(Tap.NOT_NOW, stringResource(R.string.not_now), Modifier.padding(top = 4.dp)) { vm.panel = null }

    if (!inSettings) return
    // Before the first permission there is nothing to try yet.
    if (Reminder.canNotify(context)) {
        PlainRow(stringResource(R.string.reminder_test), Modifier.padding(top = 8.dp), Tap.REMINDER_TEST, onClick = { vm.testReminder() }) { AppIcon(R.drawable.ic_ring, size = 20, tint = colors.onSurfaceVariant) }
    }
    PlainRow(stringResource(R.string.phone_notifications), Modifier.padding(top = 8.dp), Tap.PHONE_NOTIFICATIONS, onClick = { context.openNotificationSettings() }) {
        AppIcon(R.drawable.ic_next, size = 20, tint = colors.onSurfaceVariant)
    }
}

fun Context.openNotificationSettings() {
    startActivity(Intent(SystemSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(SystemSettings.EXTRA_APP_PACKAGE, packageName))
}

fun Context.openWifiSettings() {
    try {
        startActivity(Intent(SystemSettings.ACTION_WIFI_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(SystemSettings.ACTION_SETTINGS))
    }
}

fun themeName(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

/** Three small pictures of the app: the page, its main card and a flat box. */
@Composable
fun ThemePanel(vm: AppViewModel, state: UiState) {
    PanelTitle(stringResource(R.string.theme))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        ThemeMode.entries.forEach { mode ->
            val on = mode == state.settings.theme
            val name = stringResource(themeName(mode))
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).choosable(Tap.THEME_CHOICE, on) { vm.setTheme(mode) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(.7f).border(3.dp, if (on) colors.primary else Color.Transparent, RoundedCornerShape(24.dp)).padding(6.dp)
                        .clip(RoundedCornerShape(18.dp)).border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp)).drawBehind {
                            val corner = CornerRadius(8.dp.toPx())
                            fun half(dark: Boolean) {
                                drawRect(if (dark) DarkPage.scheme.background else LightPage.scheme.background)
                                drawRoundRect(if (dark) MiniDarkBox else LightPage.box, Offset(size.width * .12f, size.height * .56f), Size(size.width * .76f, size.height * .3f), corner)
                            }
                            half(dark = mode == ThemeMode.DARK)
                            if (mode == ThemeMode.SYSTEM) clipRect(left = size.width / 2) { half(dark = true) }
                            val card = Offset(size.width * .12f, size.height * .12f)
                            val large = Size(size.width * .76f, size.height * .36f)
                            drawRoundRect(Brush.linearGradient(MiniCard, card, card + Offset(large.width, large.height)), card, large, corner)
                        },
                )
                Text(
                    name, Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), color = if (on) colors.primary else colors.onSurface,
                    fontSize = 13.sp, lineHeight = 18.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The automatic backup belongs to Android, which tells an app neither how to switch it nor whether it is on. So there is only a note. */
@Composable
fun BackupPanel(vm: AppViewModel) {
    // The panel closes first, because a message at the bottom would be hidden behind it.
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) { vm.panel = null; vm.saveBackup(uri) }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { vm.panel = null; vm.openBackup(uri) }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) { vm.panel = null; vm.export(uri) }
    }
    PanelHead(R.drawable.ic_backup, Accent.TEAL, stringResource(R.string.backup_and_data), stringResource(R.string.backup_text))
    PlainRow(stringResource(R.string.automatic_backup)) { Muted(stringResource(R.string.backup_by_google)) }
    TileRow(
        3, Modifier.padding(top = 8.dp),
        { Tile(Tap.BACKUP_SAVE, R.drawable.ic_file, Accent.BLUE, stringResource(R.string.save_file), it) { saveFile.launch("365Saver-backup-${vm.today}.json") } },
        // Every type is offered, because file apps disagree about what a .json file is. The content is checked anyway.
        { Tile(Tap.BACKUP_OPEN, R.drawable.ic_restore, Accent.VIOLET, stringResource(R.string.restore), it) { openFile.launch(arrayOf("*/*")) } },
        { Tile(Tap.BACKUP_SHEET, R.drawable.ic_table, Accent.GREEN, stringResource(R.string.spreadsheet), it) { export.launch("365Saver.csv") } },
    )
    SecondaryButton(Tap.DELETE_ALL, stringResource(R.string.delete_all), Modifier.padding(top = 4.dp), color = Accent.ROSE.color) { vm.panel = Panel.DeleteAll }
}

/** Nothing was saved for a week, or often less than the card said: the old and the new maximum side by side. */
@Composable
fun LighterPlanPanel(vm: AppViewModel, state: UiState, stats: Stats) {
    PanelHead(R.drawable.ic_bulb_fill, Accent.ORANGE, stringResource(R.string.lighter_title), stringResource(if (stats.savesLess) R.string.lighter_own else R.string.lighter_text))
    Row(
        Modifier.fillMaxWidth().padding(bottom = 20.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        Box(Modifier.weight(1f, fill = false).background(colors.surfaceVariant, RoundedCornerShape(20.dp)).padding(horizontal = 20.dp, vertical = 12.dp)) {
            val old = state.money.units(stats.challenge.nextPlan(stats.today).toLong())
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(textDecoration = TextDecoration.LineThrough),
            ) { FitText(old, 24, colors.onSurfaceVariant, FontWeight.Bold) }
        }
        AppIcon(R.drawable.ic_arrow)
        Box(Modifier.weight(1f, fill = false).background(Accent.ORANGE.tint(.18f), RoundedCornerShape(20.dp)).padding(horizontal = 20.dp, vertical = 12.dp)) {
            FitText(state.money.units(LIGHT_MAX.toLong()), 24, Accent.ORANGE.color, FontWeight.Bold)
        }
    }
    PrimaryButton(Tap.LIGHTER_PLAN, stringResource(R.string.lighter_yes)) { vm.useLighterPlan() }
    SecondaryButton(Tap.NOT_NOW, stringResource(R.string.lighter_no), Modifier.padding(top = 4.dp)) { vm.panel = null }
}

@Composable
fun UpdatePanel(vm: AppViewModel) {
    PanelHead(R.drawable.ic_restart, Accent.GREEN, stringResource(R.string.update_title), stringResource(R.string.update_text))
    PrimaryButton(Tap.UPDATE_INSTALL, stringResource(R.string.update_restart)) {
        vm.panel = null
        vm.updates.install()
    }
    SecondaryButton(Tap.NOT_NOW, stringResource(R.string.not_now), Modifier.padding(top = 4.dp)) { vm.panel = null }
}

@Composable
fun AnnouncementPanel(vm: AppViewModel, panel: Panel.Announcement) {
    PanelHead(R.drawable.ic_notifications_fill, Accent.GREEN, panel.title.ifEmpty { stringResource(R.string.app_name) }, panel.message.ifEmpty { null })
    PrimaryButton(Tap.OK, stringResource(R.string.got_it)) { vm.panel = null }
}

@Composable
fun HowItWorksPanel(vm: AppViewModel, state: UiState) {
    PanelHead(R.drawable.ic_help, Accent.BLUE, stringResource(R.string.how_title))
    Point(R.drawable.ic_tap, Accent.GREEN, stringResource(R.string.help_today_open))
    Point(R.drawable.ic_savings, Accent.BLUE, keepText(state))
    Point(R.drawable.ic_check, Accent.ORANGE, stringResource(R.string.help_today_save))
    Point(R.drawable.ic_edit, Accent.VIOLET, stringResource(R.string.how_changed))
    Point(R.drawable.ic_starting_soon, Accent.TEAL, stringResource(R.string.how_first_week))
    Point(R.drawable.ic_schedule, Accent.ROSE, stringResource(R.string.how_missed))
    PrimaryButton(Tap.OK, stringResource(R.string.got_it), Modifier.padding(top = 12.dp)) { vm.panel = null }
}

/** Names only the places that can be chosen. */
@Composable
private fun keepText(state: UiState) = stringResource(if (Place.UPI in placesFor(state.country)) R.string.help_today_keep else R.string.help_today_keep_other)

/** What one of the four main pages is for, in three lines. */
@Composable
fun HelpPanel(vm: AppViewModel, state: UiState, page: Screen) {
    val title: Int
    val lines: List<Pair<Int, String>>
    when (page) {
        Screen.CALENDAR -> {
            title = R.string.calendar
            lines = listOf(
                R.drawable.ic_check to stringResource(R.string.help_calendar_saved), R.drawable.ic_schedule to stringResource(R.string.help_calendar_late),
                R.drawable.ic_tap to stringResource(R.string.help_calendar_fill),
            )
        }
        Screen.PROGRESS -> {
            title = R.string.progress
            lines = listOf(
                R.drawable.ic_savings to stringResource(R.string.help_progress_saved), R.drawable.ic_trending_up to stringResource(R.string.help_progress_end),
                R.drawable.ic_add to stringResource(R.string.help_progress_extra),
            )
        }
        Screen.GOAL -> {
            title = R.string.goal
            lines = listOf(
                R.drawable.ic_flag to stringResource(R.string.help_goal_choose), R.drawable.ic_savings to stringResource(R.string.help_goal_fill),
                R.drawable.ic_calendar to stringResource(R.string.help_goal_when),
            )
        }
        else -> {
            title = R.string.today
            lines = listOf(
                R.drawable.ic_tap to stringResource(R.string.help_today_open), R.drawable.ic_savings to keepText(state),
                R.drawable.ic_check to stringResource(R.string.help_today_save),
            )
        }
    }
    SheetTitle(stringResource(title))
    lines.zip(listOf(Accent.GREEN, Accent.BLUE, Accent.ORANGE)).forEach { (line, accent) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(56.dp).background(accent.tint(.18f), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { AppIcon(line.first, size = 28, tint = accent.color) }
            Text(line.second, Modifier.weight(1f), fontSize = 17.sp, lineHeight = 25.sp)
        }
    }
    PrimaryButton(Tap.OK, stringResource(R.string.got_it), Modifier.padding(top = 16.dp)) { vm.panel = null }
}

/** The owner's page. Google Play shows the same address. */
private const val PRIVACY_POLICY_URL = "https://sites.google.com/view/365-saver/home"

@Composable
fun PrivacyPanel(vm: AppViewModel) {
    PanelHead(R.drawable.ic_shield, Accent.GREEN, stringResource(R.string.privacy))
    Point(R.drawable.ic_phone, Accent.BLUE, stringResource(R.string.privacy_phone))
    Point(R.drawable.ic_chart, Accent.TEAL, stringResource(R.string.privacy_usage))
    if (vm.growth.values.ads.adsEnabled) Point(R.drawable.ic_public, Accent.ORANGE, stringResource(R.string.privacy_ads))
    Point(R.drawable.ic_bank, Accent.VIOLET, stringResource(R.string.privacy_no_bank))
    PrimaryButton(Tap.OK, stringResource(R.string.got_it), Modifier.padding(top = 12.dp)) { vm.panel = null }
    val context = LocalContext.current
    SecondaryButton(Tap.PRIVACY_POLICY, stringResource(R.string.privacy_policy), Modifier.padding(top = 4.dp)) {
        if (!context.openPage(PRIVACY_POLICY_URL)) {
            vm.panel = null // The message would be hidden behind it.
            vm.say(R.string.no_browser)
        }
    }
}

@Composable
private fun Point(@DrawableRes icon: Int, accent: Accent, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconTile(icon, accent)
        Text(text, Modifier.weight(1f))
    }
}
