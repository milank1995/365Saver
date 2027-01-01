package com.saver365.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.saver365.app.growth.Page
import com.saver365.app.growth.Tap

/** Reports a tap together with the page that is open. */
val LocalTaps = staticCompositionLocalOf<(Tap) -> Unit> { error("Wrap the content in App") }

/**
 * Everything that can be tapped goes through this file, so that each tap is reported once and no button is forgotten.
 * GrowthNamesTest looks for buttons that do not.
 */
@Composable
fun reported(button: Tap, onClick: () -> Unit): () -> Unit {
    val report = LocalTaps.current
    return { report(button); onClick() }
}

@Composable
fun Modifier.tappable(button: Tap, enabled: Boolean = true, role: Role? = Role.Button, onClick: () -> Unit): Modifier =
    clickable(enabled = enabled, role = role, onClick = reported(button, onClick))

@Composable
fun Modifier.choosable(button: Tap, selected: Boolean, enabled: Boolean = true, role: Role = Role.RadioButton, onClick: () -> Unit): Modifier =
    selectable(selected, enabled = enabled, role = role, onClick = reported(button, onClick))

@Composable
fun Modifier.switchable(button: Tap, on: Boolean, onChange: (Boolean) -> Unit): Modifier {
    val report = LocalTaps.current
    return toggleable(on, role = Role.Switch) { report(button); onChange(it) }
}

/** What is on top: a panel, or else the page. */
fun pageName(panel: Panel?, screen: Screen, setup: Boolean): Page = when (panel) {
    null -> when (screen) {
        Screen.TODAY -> Page.TODAY
        Screen.CALENDAR -> Page.CALENDAR
        Screen.PROGRESS -> Page.PROGRESS
        Screen.GOAL -> Page.GOAL
        Screen.SETTINGS -> Page.SETTINGS
        Screen.LANGUAGE -> if (setup) Page.SETUP_LANGUAGE else Page.LANGUAGE
        Screen.COUNTRY -> if (setup) Page.SETUP_COUNTRY else Page.COUNTRY
        Screen.PLAN -> Page.SETUP_PLAN
        Screen.START -> Page.SETUP_START
        Screen.CHANGE_PLAN -> Page.CHANGE_PLAN
        Screen.SHARE -> Page.SHARE
        Screen.WIDGET -> Page.WIDGET
    }
    is Panel.CustomPlan -> Page.PANEL_CUSTOM_PLAN
    is Panel.DayInfo -> Page.PANEL_DAY
    is Panel.AddEntry -> if (panel.withdraw) Page.PANEL_WITHDRAWAL else Page.PANEL_EXTRA
    is Panel.EditGoal -> Page.PANEL_GOAL
    is Panel.ReminderTime -> Page.PANEL_REMINDER
    is Panel.ThemeChoice -> Page.PANEL_THEME
    is Panel.AutomaticBackup -> Page.PANEL_BACKUP
    is Panel.LighterPlan -> Page.PANEL_LIGHTER_PLAN
    is Panel.HowItWorks -> Page.PANEL_HOW
    is Panel.Privacy -> Page.PANEL_PRIVACY
    is Panel.VideoOffer -> Page.PANEL_VIDEO
    is Panel.UpdateReady -> Page.PANEL_UPDATE
    is Panel.Announcement -> Page.PANEL_ANNOUNCEMENT
    is Panel.RemoveDay -> Page.DIALOG_REMOVE_DAY
    is Panel.RemoveEntry -> Page.DIALOG_REMOVE_ENTRY
    is Panel.ReplaceChallenge -> Page.DIALOG_NEW_CHALLENGE
    is Panel.DeleteAll -> Page.DIALOG_DELETE_ALL
    is Panel.RestoreBackup -> Page.DIALOG_RESTORE
    is Panel.DaysReached -> Page.CELEBRATION_DAYS
    is Panel.GoalReached -> Page.CELEBRATION_GOAL
}
