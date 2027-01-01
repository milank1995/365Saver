package com.saver365.app.ui

import android.content.ActivityNotFoundException
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.saver365.app.R
import com.saver365.app.ads.DebugTools
import com.saver365.app.growth.Tap
import com.saver365.app.growth.sharesUsage
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.DOUBLE_MAX
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.Stats
import com.saver365.app.reminder.Reminder
import com.saver365.app.reminder.ReminderRow
import com.saver365.app.reminder.reminderRow

@Composable
fun SettingsScreen(vm: AppViewModel, state: UiState, stats: Stats) {
    val context = LocalContext.current
    val settings = state.settings

    ChallengeCard(vm, state, stats)

    Group {
        val label = stringResource(R.string.reminder)
        // Looked up again when the user comes back from the question or from the phone settings.
        var allowed by remember { mutableStateOf(Reminder.canNotify(context)) }
        LifecycleResumeEffect(Unit) {
            allowed = Reminder.canNotify(context)
            onPauseOrDispose { }
        }
        val allow = rememberAllowNotifications { given -> if (given) allowed = Reminder.canNotify(context) else vm.reminderDenied() }
        val row = reminderRow(settings.reminderOn, allowed)
        // Two parts to tap: the row opens the panel, the switch turns it on and off at once.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Item(
                Tap.REMINDER, R.drawable.ic_notifications, Accent.ROSE, label, if (row == ReminderRow.ON) timeText(settings.reminderMinute) else stringResource(R.string.off),
                Modifier.weight(1f), arrow = false,
            ) { if (row == ReminderRow.NOT_ALLOWED) allow() else vm.panel = Panel.ReminderTime }
            Box(
                Modifier.switchable(Tap.REMINDER_SWITCH, row == ReminderRow.ON) { on ->
                    when {
                        row == ReminderRow.NOT_ALLOWED -> allow()
                        !on -> vm.stopReminder()
                        settings.reminderAsked && Reminder.canNotify(context) -> vm.setReminder(settings.reminderMinute, timeText(settings.reminderMinute))
                        else -> vm.panel = Panel.ReminderTime
                    }
                }.semantics { contentDescription = label }.heightIn(min = 48.dp).padding(start = 12.dp),
                contentAlignment = Alignment.Center,
            ) { OnOff(row == ReminderRow.ON) }
        }
        Line()
        Item(Tap.WIDGET, R.drawable.ic_widget, Accent.BLUE, stringResource(R.string.widget)) { vm.open(Screen.WIDGET) }
        Line()
        Item(Tap.BACKUP, R.drawable.ic_backup, Accent.TEAL, stringResource(R.string.backup_and_data)) { vm.panel = Panel.AutomaticBackup }
    }

    Group {
        Item(Tap.LANGUAGE, R.drawable.ic_translate, Accent.VIOLET, stringResource(R.string.language), languageName(currentLanguage())) { vm.open(Screen.LANGUAGE) }
        Line()
        Item(Tap.COUNTRY, R.drawable.ic_public, Accent.BLUE, stringResource(R.string.country), state.country.displayName(appLocale()) + ", " + state.country.symbol) { vm.open(Screen.COUNTRY) }
        Line()
        Item(Tap.THEME, R.drawable.ic_contrast, Accent.ORANGE, stringResource(R.string.theme), stringResource(themeName(settings.theme))) { vm.panel = Panel.ThemeChoice }
        Line()
        ItemRow(R.drawable.ic_vibration, Accent.GREEN, stringResource(R.string.vibration), null, Modifier.switchable(Tap.VIBRATION, settings.vibration) { vm.setVibration(it) }) {
            OnOff(settings.vibration)
        }
        Line()
        val shares = sharesUsage(settings, vm.phoneCountry)
        ItemRow(R.drawable.ic_chart, Accent.TEAL, stringResource(R.string.usage_data), stringResource(R.string.usage_data_text), Modifier.switchable(Tap.USAGE_DATA, shares) { vm.setShareUsage(it) }) {
            OnOff(shares)
        }
        // Google says where the consent question must stay in reach.
        if (vm.ads.needsChoices) {
            Line()
            Item(Tap.PRIVACY_CHOICES, R.drawable.ic_shield, Accent.GREEN, stringResource(R.string.privacy_choices)) { context.findActivity()?.let(vm.ads::showChoices) }
        }
    }

    val shareText = stringResource(R.string.share_app_text) + " https://play.google.com/store/apps/details?id=" + context.packageName
    TileRow(
        4, Modifier.padding(top = 12.dp),
        { Tile(Tap.HOW_IT_WORKS, R.drawable.ic_help, Accent.BLUE, stringResource(R.string.how_title), it) { vm.panel = Panel.HowItWorks } },
        { Tile(Tap.SHARE_APP, R.drawable.ic_share, Accent.VIOLET, stringResource(R.string.share_app), it) { context.shareText(shareText) } },
        { Tile(Tap.RATE_APP, R.drawable.ic_star, Accent.ORANGE, stringResource(R.string.rate_app), it) { context.openStorePage() } },
        { Tile(Tap.PRIVACY, R.drawable.ic_shield, Accent.GREEN, stringResource(R.string.privacy), it) { vm.panel = Panel.Privacy } },
    )

    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    Muted(stringResource(R.string.version, version), DebugTools.entry(Modifier).fillMaxWidth().padding(top = 16.dp), TextAlign.Center)
}

/**
 * Asks for notifications: Android's own question while it still comes, otherwise the phone settings for this app.
 * [onAnswer] is only called after a question that was shown.
 */
@Composable
private fun rememberAllowNotifications(onAnswer: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val permission = Manifest.permission.POST_NOTIFICATIONS
    // Android says so after a first "no". After the second one it does not ask any more and answers by itself.
    fun refusedOnce() = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    var before by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { given ->
        if (given || before || refusedOnce()) onAnswer(given) else context.openNotificationSettings()
    }
    return {
        if (Build.VERSION.SDK_INT >= 33 && !Reminder.hasPermission(context)) {
            before = refusedOnce()
            ask.launch(permission)
        } else context.openNotificationSettings()
    }
}

/** Where the challenge stands, and the two ways to change it. */
@Composable
private fun ChallengeCard(vm: AppViewModel, state: UiState, stats: Stats) {
    val c = stats.challenge
    val locale = appLocale()
    GlassCard(padding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp)) {
        Text(stringResource(R.string.your_challenge), color = Accent.GREEN.color, fontWeight = FontWeight.SemiBold)
        if (stats.today < 0) {
            FitText(stringResource(R.string.starting_soon), 40, colors.onSurface, FontWeight.Bold, maxScale = 1.3f)
        } else {
            val day = stringResource(R.string.day_short, minOf(stats.today + 1, c.length).toString())
            Row {
                FittedNumber(day, day, 52, 1.3f, Modifier.weight(1f, fill = false).alignByBaseline())
                Spacer(Modifier.width(8.dp))
                FitText("/ ${c.length}", 20, colors.onSurfaceVariant, FontWeight.Medium, Modifier.alignByBaseline(), maxScale = 1.3f)
            }
        }
        Bar((stats.today + 1f) / c.length, Modifier.padding(top = 12.dp, bottom = 8.dp), dot = true)
        FlowRow(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Muted(c.start.long(locale), Modifier.padding(end = 12.dp))
            Muted(c.end.long(locale))
        }
        Line()
        if (stats.today < c.length - 1) {
            val plan = c.nextPlan(stats.today)
            Item(Tap.CHANGE_PLAN, R.drawable.ic_tune, Accent.GREEN, stringResource(R.string.plan), planName(plan) ?: stringResource(R.string.own_plan_up_to, state.money.units(plan.toLong()))) { vm.openChangePlan() }
            Line()
        }
        Item(Tap.NEW_CHALLENGE, R.drawable.ic_restart, Accent.ORANGE, stringResource(R.string.new_challenge)) { vm.prepareNewChallenge() }
    }
}

@Composable
private fun planName(maxUnits: Int): String? = when (maxUnits) {
    LIGHT_MAX -> stringResource(R.string.plan_light)
    BASE_MAX -> stringResource(R.string.plan_classic)
    DOUBLE_MAX -> stringResource(R.string.plan_double)
    else -> null
}

/** Rows that belong together share one box. */
@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) = Outlined(Modifier.padding(top = 12.dp)) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), content = content)
}

@Composable
private fun Line() = HorizontalDivider(color = colors.outlineVariant)

@Composable
private fun Item(button: Tap, icon: Int, accent: Accent, title: String, value: String? = null, modifier: Modifier = Modifier, arrow: Boolean = true, onClick: () -> Unit) {
    val tight = isTight()
    ItemRow(icon, accent, title, value.takeIf { tight }, modifier.tappable(button, onClick = onClick)) {
        if (value != null && !tight) Muted(value, Modifier.widthIn(max = 150.dp), TextAlign.End)
        if (arrow) AppIcon(R.drawable.ic_next, size = 20, tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun ItemRow(icon: Int, accent: Accent, title: String, below: String?, modifier: Modifier, end: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(icon, accent)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            if (below != null) Muted(below)
        }
        end()
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.findActivity(); else -> null }

private fun Context.shareText(text: String) {
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
}

/** Works once the app is live on Google Play. */
private fun Context.openStorePage() {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
    } catch (_: ActivityNotFoundException) {
        openPage("https://play.google.com/store/apps/details?id=$packageName") // No store on this phone.
    }
}

/** Returns false when the phone has no browser. */
fun Context.openPage(address: String): Boolean = try {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)))
    true
} catch (_: ActivityNotFoundException) {
    false
}
