package com.saver365.app.growth

import com.saver365.app.data.GoalKind
import com.saver365.app.data.ThemeMode
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.DOUBLE_MAX
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.Place

/**
 * Every name that Firebase gets to see is in this file, and only here.
 * An event can be made only from the fixed lists below, so an amount, a day number, a date or a typed text cannot get into one.
 */
interface Name { val id: String }

/** Pages, panels and dialogs. */
enum class Page(override val id: String) : Name {
    SETUP_LANGUAGE("setup_language"), SETUP_COUNTRY("setup_country"), SETUP_PLAN("setup_plan"), SETUP_START("setup_start"),
    TODAY("today"), CALENDAR("calendar"), PROGRESS("progress"), GOAL("goal"), SETTINGS("settings"),
    LANGUAGE("language"), COUNTRY("country"), CHANGE_PLAN("change_plan"), SHARE("share"), WIDGET("widget"),
    PANEL_CUSTOM_PLAN("panel_custom_plan"), PANEL_DAY("panel_day"), PANEL_EXTRA("panel_extra"), PANEL_WITHDRAWAL("panel_withdrawal"),
    PANEL_GOAL("panel_goal"), PANEL_REMINDER("panel_reminder"), PANEL_THEME("panel_theme"), PANEL_BACKUP("panel_backup"),
    PANEL_LIGHTER_PLAN("panel_lighter_plan"), PANEL_HOW("panel_how"), PANEL_PRIVACY("panel_privacy"), PANEL_VIDEO("panel_video"), PANEL_UPDATE("panel_update"),
    DIALOG_REMOVE_DAY("dialog_remove_day"), DIALOG_REMOVE_ENTRY("dialog_remove_entry"), DIALOG_NEW_CHALLENGE("dialog_new_challenge"),
    DIALOG_DELETE_ALL("dialog_delete_all"), DIALOG_RESTORE("dialog_restore"),
    CELEBRATION_DAYS("celebration_days"), CELEBRATION_GOAL("celebration_goal"),
    /** The two buttons in the reminder. They are tapped outside the app. */
    NOTIFICATION("notification"),
}

/** Everything that can be tapped. A choice that shows an amount or a date has one name for all its values. */
enum class Tap(override val id: String) : Name {
    BACK("back"), CLOSE("close"), CANCEL("cancel"), OK("ok"), NOT_NOW("not_now"), CONTINUE("continue"), SAVE("save"), UNDO("undo"),
    TAB_TODAY("tab_today"), TAB_CALENDAR("tab_calendar"), TAB_PROGRESS("tab_progress"), TAB_GOAL("tab_goal"), SETTINGS("settings"),
    LANGUAGE_CHOICE("language_choice"), COUNTRY("country"), COUNTRY_CHOICE("country_choice"),
    PLAN_CHOICE("plan_choice"), QUICK_AMOUNT("quick_amount"), START_DATE("start_date"), START_QUICK("start_quick"), START_DAY("start_day"),
    START_LENGTH("start_length"), START_CHALLENGE("start_challenge"), CHANGE_PLAN("change_plan"), APPLY_PLAN("apply_plan"), LIGHTER_PLAN("lighter_plan"),
    PREVIOUS_MONTH("previous_month"), NEXT_MONTH("next_month"), CALENDAR_DAY("calendar_day"), CALENDAR_MONTH("calendar_month"), WEEK_DAY("week_day"),
    OPEN_DAY("open_day"), SMALLER("smaller"), SMALLER_VIDEO("smaller_video"), VIDEO_WATCH("video_watch"), PLACE("place"), START_TODAY("start_today"), NEW_CHALLENGE("new_challenge"),
    GOAL_ROW("goal_row"), PENDING_ROW("pending_row"), GO_TO_TODAY("go_to_today"),
    EXTRA("extra"), WITHDRAWAL("withdrawal"), REMOVE("remove"), CHART_VIEW("chart_view"),
    GOAL_KIND("goal_kind"), GOAL_EDIT("goal_edit"),
    SHARE("share"), SHARE_SEND("share_send"), SHARE_MODE("share_mode"), SHARE_COLOR("share_color"),
    REMINDER("reminder"), REMINDER_SWITCH("reminder_switch"), REMINDER_TIME("reminder_time"), REMINDER_OWN_TIME("reminder_own_time"),
    REMINDER_START("reminder_start"), REMINDER_STOP("reminder_stop"), REMINDER_TEST("reminder_test"), REMINDER_LATER("reminder_later"),
    PHONE_NOTIFICATIONS("phone_notifications"),
    WIDGET("widget"), WIDGET_ADD("widget_add"), LANGUAGE("language"), THEME("theme"), THEME_CHOICE("theme_choice"), VIBRATION("vibration"),
    USAGE_DATA("usage_data"), HOW_IT_WORKS("how_it_works"), SHARE_APP("share_app"), RATE_APP("rate_app"), PRIVACY("privacy"), PRIVACY_POLICY("privacy_policy"), PRIVACY_CHOICES("privacy_choices"),
    BACKUP("backup"), BACKUP_SAVE("backup_save"), BACKUP_OPEN("backup_open"), BACKUP_SHEET("backup_sheet"), DELETE_ALL("delete_all"),
    CONFIRM("confirm"), UPDATE_INSTALL("update_install"),
}

enum class PlanName(override val id: String) : Name {
    LIGHT("light"), CLASSIC("classic"), DOUBLE("double"), CUSTOM("custom");

    companion object {
        /** An own maximum is an amount, so it is only "custom". */
        fun of(maxUnits: Int?): PlanName = when (maxUnits) { LIGHT_MAX -> LIGHT; BASE_MAX -> CLASSIC; DOUBLE_MAX -> DOUBLE; else -> CUSTOM }
    }
}

enum class StartName(override val id: String) : Name { TODAY("today"), FUTURE("future") }
enum class DayKind(override val id: String) : Name { TODAY("today"), LATE("late") }
enum class SmallerBy(override val id: String) : Name { FREE("free"), VIDEO("video") }
enum class OnOffName(override val id: String) : Name { ON("on"), OFF("off") }
enum class ShareMode(override val id: String) : Name { PERCENT("percent"), AMOUNT("amount") }
enum class FileKind(override val id: String) : Name { FILE("file"), SHEET("sheet") }
enum class BannerResult(override val id: String) : Name { SHOWN("shown"), EMPTY("empty"), ERROR("error") }
enum class LanguageName(override val id: String) : Name { ENGLISH("en"), HINDI("hi"), HINGLISH("hi_latn") }

enum class PlaceName(override val id: String) : Name {
    BANK("bank"), UPI("upi"), CASH("cash"), OTHER("other");

    companion object {
        fun of(place: Place): PlaceName = when (place) { Place.BANK -> BANK; Place.UPI -> UPI; Place.CASH -> CASH; Place.OTHER -> OTHER }
    }
}

enum class GoalName(override val id: String) : Name {
    PHONE("phone"), TRIP("trip"), BIKE("bike"), HOME("home"), STUDY("study"), WEDDING("wedding"), SAFE("safe"), OTHER("other");

    companion object {
        fun of(kind: GoalKind): GoalName = when (kind) {
            GoalKind.PHONE -> PHONE; GoalKind.TRIP -> TRIP; GoalKind.BIKE -> BIKE; GoalKind.HOME -> HOME
            GoalKind.STUDY -> STUDY; GoalKind.WEDDING -> WEDDING; GoalKind.SAFE -> SAFE; GoalKind.OTHER -> OTHER
        }
    }
}

enum class ThemeName(override val id: String) : Name {
    SYSTEM("system"), LIGHT("light"), DARK("dark");

    companion object {
        fun of(mode: ThemeMode): ThemeName = when (mode) { ThemeMode.SYSTEM -> SYSTEM; ThemeMode.LIGHT -> LIGHT; ThemeMode.DARK -> DARK }
    }
}

/** What Firebase knows about a user. Nothing else may be added. */
enum class UserProperty(val id: String) { LANGUAGE("app_language"), PLAN("plan"), THEME("theme") }

/** The constructor is private: what is not in this list cannot be sent. */
class Event private constructor(val name: String, vararg params: Pair<String, Name>) {
    val params: Map<String, Name> = mapOf(*params)

    override fun equals(other: Any?) = other is Event && other.name == name && other.params == params
    override fun hashCode() = name.hashCode() * 31 + params.hashCode()
    override fun toString() = name + params.mapValues { it.value.id }

    companion object {
        fun screenView(page: Page) = Event("screen_view", "screen_name" to page)
        fun buttonTap(button: Tap, page: Page) = Event("button_tap", "button" to button, "page" to page)
        fun setupComplete(plan: PlanName, start: StartName) = Event("setup_complete", "plan" to plan, "start" to start)
        val dayOpened = Event("day_opened")
        val firstDaySaved = Event("first_day_saved")
        fun daySaved(kind: DayKind, place: PlaceName) = Event("day_saved", "kind" to kind, "place" to place)
        val dayUndone = Event("day_undone")
        fun smallerUsed(by: SmallerBy) = Event("smaller_used", "by" to by)
        val streak7 = Event("streak_7")
        val streak30 = Event("streak_30")
        val streak100 = Event("streak_100")
        val streakLost = Event("streak_lost")
        fun goalCreated(kind: GoalName) = Event("goal_created", "kind" to kind)
        fun reminderSet(state: OnOffName) = Event("reminder_set", "state" to state)
        val reminderOpened = Event("reminder_opened")
        fun widgetSet(state: OnOffName) = Event("widget_set", "state" to state)
        fun shareSent(mode: ShareMode) = Event("share_sent", "mode" to mode)
        fun backupMade(type: FileKind) = Event("backup_made", "type" to type)
        fun backupRestored(type: FileKind) = Event("backup_restored", "type" to type)
        fun bannerResult(result: BannerResult) = Event("banner_result", "result" to result)
        val challengeComplete = Event("challenge_complete")
        val challengeRestarted = Event("challenge_restarted")
    }
}

/** Switches in Firebase Remote Config, with the value that counts until one was fetched. Most of them are for the ads. */
enum class Remote(val key: String, val default: Any) {
    ADS_ENABLED("ads_enabled", false),
    ADS_BANNER_TODAY("ads_banner_today", true),
    ADS_BANNER_CALENDAR("ads_banner_calendar", true),
    ADS_BANNER_PROGRESS("ads_banner_progress", true),
    ADS_BANNER_GOAL("ads_banner_goal", true),
    ADS_BANNER_SETTINGS("ads_banner_settings", true),
    ADS_REWARDED_SMALLER("ads_rewarded_smaller", true),
    ADS_MIN_SAVED_DAYS("ads_min_saved_days", 7L),
    REVIEW_ENABLED("review_enabled", true),
    UPDATE_MIN_VERSION("update_min_version", 0L),
}
