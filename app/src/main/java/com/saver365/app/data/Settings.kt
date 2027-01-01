package com.saver365.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.saver365.app.logic.Place
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Background of the progress card that the user shares. */
/** The looks of the share card. The names are stored, so they stay as they are. */
enum class CardColor { GREEN, BLUE, PLUM, DARK, WHITE }

enum class GoalKind { PHONE, TRIP, BIKE, HOME, STUDY, WEDDING, SAFE, OTHER }

data class Settings(
    val countryCode: String? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val reminderOn: Boolean = false,
    val reminderMinute: Int = 20 * 60,
    val reminderAsked: Boolean = false,
    val place: Place = Place.BANK,
    val goalKind: GoalKind = GoalKind.PHONE,
    val goalName: String = "",
    val goalMinor: Long = 0,
    val celebrated: Set<String> = emptySet(),
    val helpShownOn: Int = -100,
    val shareAmount: Boolean = false,
    val shareColor: CardColor = CardColor.GREEN,
    val vibration: Boolean = true,
    /** Usage data. The switch for it is hidden. Null: the region decides, see sharesUsage. A choice made while the switch was there still counts. */
    val shareUsage: Boolean? = null,
    /** What was already reported as reached for the first time, see Milestones.kt. */
    val counted: Set<String> = emptySet(),
    /** The missed day that ended the last reported streak. */
    val lostStreakOn: Int = -1,
    /** The own daily maximum in units, kept while a standard plan counts. 0 without one. */
    val ownPlan: Int = 0,
) {
    /** Marks in [celebrated] that this goal was reached. */
    val goalKey: String get() = "goal$goalMinor$goalKind"

    /** Like for a new user. The same goal may be celebrated again when it is set again. */
    fun withoutGoal() = copy(goalKind = GoalKind.PHONE, goalMinor = 0, goalName = "", celebrated = celebrated - goalKey)
}

private val Context.store by preferencesDataStore("settings")

class SettingsStore(private val context: Context) {
    val flow: Flow<Settings> = context.store.data.map(::read)

    suspend fun update(change: (Settings) -> Settings) {
        context.store.edit { p ->
            val s = change(read(p))
            if (s.countryCode != null) p[COUNTRY] = s.countryCode else p.remove(COUNTRY)
            p[THEME] = s.theme.name
            p[REMINDER_ON] = s.reminderOn
            p[REMINDER_MINUTE] = s.reminderMinute
            p[REMINDER_ASKED] = s.reminderAsked
            p[PLACE] = s.place.name
            p[GOAL_KIND] = s.goalKind.name
            p[GOAL_NAME] = s.goalName
            p[GOAL_MINOR] = s.goalMinor
            p[CELEBRATED] = s.celebrated
            p[HELP_SHOWN] = s.helpShownOn
            p[SHARE_AMOUNT] = s.shareAmount
            p[SHARE_COLOR] = s.shareColor.name
            p[VIBRATION] = s.vibration
            if (s.shareUsage != null) p[SHARE_USAGE] = s.shareUsage else p.remove(SHARE_USAGE)
            p[COUNTED] = s.counted
            p[LOST_STREAK] = s.lostStreakOn
            p[OWN_PLAN] = s.ownPlan
        }
    }

    private fun read(p: Preferences): Settings {
        val d = Settings()
        return Settings(
            countryCode = p[COUNTRY],
            theme = ThemeMode.entries.firstOrNull { it.name == p[THEME] } ?: d.theme,
            reminderOn = p[REMINDER_ON] ?: d.reminderOn,
            reminderMinute = p[REMINDER_MINUTE] ?: d.reminderMinute,
            reminderAsked = p[REMINDER_ASKED] ?: d.reminderAsked,
            place = Place.entries.firstOrNull { it.name == p[PLACE] } ?: d.place,
            goalKind = GoalKind.entries.firstOrNull { it.name == p[GOAL_KIND] } ?: d.goalKind,
            goalName = p[GOAL_NAME] ?: d.goalName,
            goalMinor = p[GOAL_MINOR] ?: d.goalMinor,
            celebrated = p[CELEBRATED] ?: d.celebrated,
            helpShownOn = p[HELP_SHOWN] ?: d.helpShownOn,
            shareAmount = p[SHARE_AMOUNT] ?: d.shareAmount,
            shareColor = CardColor.entries.firstOrNull { it.name == p[SHARE_COLOR] } ?: d.shareColor,
            vibration = p[VIBRATION] ?: d.vibration,
            shareUsage = p[SHARE_USAGE],
            counted = p[COUNTED] ?: d.counted,
            lostStreakOn = p[LOST_STREAK] ?: d.lostStreakOn,
            ownPlan = p[OWN_PLAN] ?: d.ownPlan,
        )
    }

    private companion object {
        val COUNTRY = stringPreferencesKey("country")
        val THEME = stringPreferencesKey("theme")
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val REMINDER_ASKED = booleanPreferencesKey("reminder_asked")
        val PLACE = stringPreferencesKey("place")
        val GOAL_KIND = stringPreferencesKey("goal_kind")
        val GOAL_NAME = stringPreferencesKey("goal_name")
        val GOAL_MINOR = longPreferencesKey("goal_minor")
        val CELEBRATED = stringSetPreferencesKey("celebrated")
        val HELP_SHOWN = intPreferencesKey("help_shown")
        val SHARE_AMOUNT = booleanPreferencesKey("share_amount")
        val SHARE_COLOR = stringPreferencesKey("share_color")
        val VIBRATION = booleanPreferencesKey("vibration")
        val SHARE_USAGE = booleanPreferencesKey("share_usage")
        val COUNTED = stringSetPreferencesKey("counted")
        val LOST_STREAK = intPreferencesKey("lost_streak")
        val OWN_PLAN = intPreferencesKey("own_plan")
    }
}
