package com.saver365.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as SystemSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.data.ThemeMode
import com.saver365.app.logic.Stats
import com.saver365.app.reminder.Reminder
import com.saver365.app.widget.TodayWidget

@Composable
fun SettingsScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val context = LocalContext.current
    val c = stats.challenge
    val locale = appLocale()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.export(uri)
    }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.saveBackup(uri)
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.openBackup(uri)
    }

    Group(R.string.group_general) {
        Item(R.drawable.ic_translate, Accent.VIOLET, R.string.language, languageName(currentLanguage())) { vm.open(Screen.LANGUAGE) }
        Item(R.drawable.ic_public, Accent.BLUE, R.string.country, state.country.displayName(locale) + ", " + state.country.symbol) { vm.open(Screen.COUNTRY) }
        Item(R.drawable.ic_contrast, Accent.ORANGE, R.string.theme, stringResource(themeName(state.settings.theme))) { vm.panel = Panel.ThemeChoice }
        SwitchItem(R.drawable.ic_vibration, Accent.ROSE, R.string.vibration, state.settings.vibration) { vm.setVibration(!state.settings.vibration) }
        Item(R.drawable.ic_widget, Accent.TEAL, R.string.widget_add, last = true) { if (!TodayWidget.requestPin(context)) vm.say(R.string.widget_manual) }
    }

    Group(R.string.group_challenge) {
        if (stats.today < c.length - 1) {
            val plan = c.nextPlan(stats.today)
            Item(R.drawable.ic_payments, Accent.GREEN, R.string.plan, stringResource(R.string.daily_max, state.money.units(plan.toLong()))) { vm.openChangePlan() }
        }
        val goal = state.settings.goalMinor
        Item(R.drawable.ic_flag, Accent.BLUE, R.string.goal, if (goal > 0) state.money.text(goal) else null) {
            if (goal > 0) vm.panel = Panel.EditGoal(state.settings.goalKind, new = false) else vm.openTab(Screen.GOAL)
        }
        Item(R.drawable.ic_restart, Accent.ORANGE, R.string.new_challenge, stringResource(R.string.until_date, c.end.long(locale)), last = true) { vm.prepareNewChallenge() }
    }

    Group(R.string.group_notifications) {
        val on = state.settings.reminderOn
        SwitchItem(R.drawable.ic_notifications, Accent.ROSE, R.string.reminder, on) { if (on) vm.stopReminder() else vm.panel = Panel.ReminderTime }
        if (on) {
            Item(R.drawable.ic_schedule, Accent.ORANGE, R.string.reminder_time, timeText(state.settings.reminderMinute)) { vm.panel = Panel.ReminderTime }
            Item(R.drawable.ic_ring, Accent.VIOLET, R.string.reminder_test) { if (Reminder.canNotify(context)) vm.testReminder() else vm.say(R.string.notifications_denied) }
        }
        Item(R.drawable.ic_settings, Accent.BLUE, R.string.phone_notifications, last = true) { context.openNotificationSettings() }
    }

    Group(R.string.group_data) {
        Item(R.drawable.ic_backup, Accent.TEAL, R.string.backup, stringResource(R.string.backup_automatic)) { vm.panel = Panel.AutomaticBackup }
        Item(R.drawable.ic_copy, Accent.BLUE, R.string.backup_save) { saveBackup.launch("365Saver-backup-${vm.today}.json") }
        // Every type is offered, because file apps disagree about what a .json file is. The content is checked anyway.
        Item(R.drawable.ic_undo, Accent.VIOLET, R.string.restore_file) { openBackup.launch(arrayOf("*/*")) }
        Item(R.drawable.ic_download, Accent.GREEN, R.string.export_csv) { export.launch("365Saver.csv") }
        Item(R.drawable.ic_delete, Accent.ROSE, R.string.delete_all, last = true) { vm.panel = Panel.DeleteAll }
    }

    Group(R.string.group_about) {
        val shareText = stringResource(R.string.share_app_text) + " https://play.google.com/store/apps/details?id=" + context.packageName
        Item(R.drawable.ic_help, Accent.BLUE, R.string.how_title) { vm.panel = Panel.HowItWorks }
        Item(R.drawable.ic_shield, Accent.GREEN, R.string.privacy) { vm.panel = Panel.Privacy }
        Item(R.drawable.ic_share, Accent.VIOLET, R.string.share_app) { context.shareText(shareText) }
        Item(R.drawable.ic_star, Accent.ORANGE, R.string.rate_app, last = true) { context.openStorePage() }
    }

    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    Muted("365Saver $version", Modifier.fillMaxWidth().padding(top = 20.dp), TextAlign.Center)
}

fun themeName(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

/** Rows that belong together share one box. */
@Composable
private fun Group(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Text(stringResource(title), Modifier.padding(top = 18.dp, bottom = 8.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
    Outlined(content = content)
}

@Composable
private fun Item(icon: Int, accent: Accent, title: Int, value: String? = null, last: Boolean = false, onClick: () -> Unit) {
    val tight = isTight()
    ItemRow(icon, accent, title, Modifier.clickable(role = Role.Button, onClick = onClick), below = value.takeIf { tight }) {
        if (value != null && !tight) Text(value, Modifier.widthIn(max = 140.dp), fontSize = 14.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.End)
        AppIcon(R.drawable.ic_next, size = 20, tint = colors.onSurfaceVariant)
    }
    if (!last) HorizontalDivider(Modifier.padding(start = 66.dp), color = colors.outlineVariant)
}

@Composable
private fun SwitchItem(icon: Int, accent: Accent, title: Int, on: Boolean, onChange: () -> Unit) {
    ItemRow(icon, accent, title, Modifier.toggleable(on, role = Role.Switch) { onChange() }) { OnOff(on) }
    HorizontalDivider(Modifier.padding(start = 66.dp), color = colors.outlineVariant)
}

@Composable
private fun ItemRow(icon: Int, accent: Accent, title: Int, modifier: Modifier, below: String? = null, end: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(icon, accent)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), fontWeight = FontWeight.Medium)
            if (below != null) Muted(below)
        }
        end()
    }
}

private fun Context.openNotificationSettings() {
    startActivity(Intent(SystemSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(SystemSettings.EXTRA_APP_PACKAGE, packageName))
}

private fun Context.shareText(text: String) {
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
}

/** Works once the app is live on Google Play. */
private fun Context.openStorePage() {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
    } catch (_: ActivityNotFoundException) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        } catch (_: ActivityNotFoundException) {
            // No store and no browser on this phone.
        }
    }
}
