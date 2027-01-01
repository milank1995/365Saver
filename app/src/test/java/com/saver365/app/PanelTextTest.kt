package com.saver365.app

import com.saver365.app.data.GoalKind
import com.saver365.app.ui.Panel
import com.saver365.app.ui.Screen
import com.saver365.app.ui.panelFromText
import com.saver365.app.ui.panelToText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The open panel comes back after Android closed the app in the background. */
class PanelTextTest {
    @Test
    fun `an open panel comes back as it was`() {
        val panels = listOf(
            Panel.CustomPlan, Panel.DayInfo(0), Panel.DayInfo(364), Panel.ChangeAmount(7), Panel.AddEntry(true), Panel.AddEntry(false), Panel.ReminderTime, Panel.ThemeChoice, Panel.AutomaticBackup,
            Panel.LighterPlan, Panel.ReplaceChallenge, Panel.DeleteAll, Panel.HowItWorks, Panel.Privacy, Panel.Help(Screen.GOAL),
        ) + GoalKind.entries.flatMap { listOf(Panel.EditGoal(it, true), Panel.EditGoal(it, false)) }
        for (panel in panels) assertEquals(panel, panelFromText(panelToText(panel)!!))
    }

    @Test
    fun `a moment that is over does not come back, and unknown text is no panel`() {
        for (panel in listOf(Panel.DaysReached(30), Panel.GoalReached, Panel.RemoveGoal, Panel.UpdateReady)) assertNull(panelToText(panel))
        for (text in listOf("", "DayInfo", "DayInfo x", "EditGoal", "EditGoal NOTHING true", "Something else")) assertNull(panelFromText(text))
    }
}
