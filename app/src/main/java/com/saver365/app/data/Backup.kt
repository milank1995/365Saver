package com.saver365.app.data

import com.saver365.app.logic.CUSTOM_MAX
import com.saver365.app.logic.CUSTOM_MIN
import com.saver365.app.logic.Countries
import com.saver365.app.logic.Place
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Everything the app knows: the running challenge and the settings. */
data class Backup(
    val challenge: ChallengeRow,
    val days: List<DayRow>,
    val plans: List<PlanRow>,
    val entries: List<EntryRow>,
    val settings: Settings,
)

/** The file is not a complete 365Saver backup. */
class BadBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The file was made by a later version of the app. */
class NewerBackupException : Exception()

/** Writes and reads the backup file. Reading checks every value, so a wrong file never reaches the saved data. */
object BackupFile {
    /** 2 added the choices for the share card, 3 the vibration switch, 4 two more colours of the share card, 5 the switch for usage data and what was counted,
     * 6 the own amount of a day; it dropped the counter of the smaller amounts, 7 the own plan that is kept beside a standard one. Raise this when the format changes, and keep [read] able to read the older versions. */
    const val VERSION = 7
    const val MAX_BYTES = 2_000_000

    private const val APP = "365Saver"
    private const val MAX_MINOR = 1_000_000_000_000_000L
    private const val MAX_NAME = 24

    fun write(b: Backup): String = JSONObject()
        .put("app", APP)
        .put("version", VERSION)
        .put("challenge", JSONObject().put("start", LocalDate.ofEpochDay(b.challenge.startEpochDay).toString()))
        .put("days", array(b.days) {
            JSONObject().put("index", it.dayIndex).put("number", it.number).put("opened", it.opened).put("place", it.place ?: JSONObject.NULL).put("ownMinor", it.ownMinor ?: JSONObject.NULL)
        })
        .put("plans", array(b.plans) { JSONObject().put("fromIndex", it.fromIndex).put("maxUnits", it.maxUnits) })
        .put("entries", array(b.entries) {
            JSONObject().put("id", it.id).put("dayIndex", it.dayIndex).put("amountMinor", it.amountMinor).put("place", it.place)
        })
        .put("goal", JSONObject().put("kind", b.settings.goalKind.name).put("name", b.settings.goalName).put("amountMinor", b.settings.goalMinor))
        .put("settings", settings(b.settings))
        .toString(1)

    private fun settings(s: Settings) = JSONObject()
        .put("country", s.countryCode ?: JSONObject.NULL)
        .put("theme", s.theme.name)
        .put("reminderOn", s.reminderOn)
        .put("reminderMinute", s.reminderMinute)
        .put("reminderAsked", s.reminderAsked)
        .put("place", s.place.name)
        .put("celebrated", JSONArray(s.celebrated.sorted()))
        .put("helpShownOn", s.helpShownOn)
        .put("shareAmount", s.shareAmount)
        .put("shareColor", s.shareColor.name)
        .put("vibration", s.vibration)
        .put("shareUsage", s.shareUsage ?: JSONObject.NULL)
        .put("counted", JSONArray(s.counted.sorted()))
        .put("lostStreakOn", s.lostStreakOn)
        .put("ownPlan", s.ownPlan)

    private fun <T> array(items: List<T>, toJson: (T) -> JSONObject) = JSONArray().apply { items.forEach { put(toJson(it)) } }

    /** Throws [NewerBackupException] or [BadBackupException] when the file cannot be used. */
    fun read(text: String): Backup = try {
        parse(JSONObject(text.removePrefix("\uFEFF")))
    } catch (e: JSONException) {
        throw BadBackupException("Not a complete JSON file", e)
    } catch (e: DateTimeParseException) {
        throw BadBackupException("Wrong date", e)
    } catch (e: StackOverflowError) {
        throw BadBackupException("Nested too deep", e)
    }

    private fun parse(root: JSONObject): Backup {
        check(root.opt("app") == APP, "app")
        val version = root.int("version", 1..Int.MAX_VALUE)
        if (version > VERSION) throw NewerBackupException()

        val days = root.getJSONArray("days").objects().map {
            DayRow(
                it.int("index", 0..365), it.int("number", 1..366), it.bool("opened"), if (it.isNull("place") && it.has("place")) null else it.enum<Place>("place").name,
                ownMinor = if (version < 6 || it.has("ownMinor") && it.isNull("ownMinor")) null else it.long("ownMinor", 1..MAX_MINOR),
            )
        }
        check(days.none { it.ownMinor != null && it.place == null }, "an own amount on a day that is not saved")
        check(days.isNotEmpty() && days.indices.all { days[it].dayIndex == it }, "days are missing")
        check(days.distinctBy { it.number }.size == days.size, "a day number comes twice")

        val plans = root.getJSONArray("plans").objects().map { PlanRow(it.int("fromIndex", 0..days.size), it.int("maxUnits", CUSTOM_MIN..CUSTOM_MAX)) }
        check(plans.any { it.fromIndex == 0 } && plans.distinctBy { it.fromIndex }.size == plans.size, "plans")

        val entries = root.getJSONArray("entries").objects().map {
            EntryRow(it.long("id", 1..Long.MAX_VALUE), it.int("dayIndex", days.indices), it.long("amountMinor", -MAX_MINOR..MAX_MINOR), it.enum<Place>("place").name)
        }
        check(entries.distinctBy { it.id }.size == entries.size, "entries")

        val start = LocalDate.parse(root.getJSONObject("challenge").text("start"))
        check(start.year in 2000..2200, "start")
        return Backup(ChallengeRow(startEpochDay = start.toEpochDay()), days, plans, entries, settings(root.getJSONObject("settings"), root.getJSONObject("goal"), version))
    }

    private fun settings(s: JSONObject, goal: JSONObject, version: Int): Settings {
        val country = if (s.has("country") && s.isNull("country")) null else s.text("country")
        check(country == null || Countries.all.any { it.code == country }, "country")
        val name = goal.text("name")
        check(name.length <= MAX_NAME, "goal name")
        // The counter of the smaller amounts is gone. An old file must still be complete.
        if (version < 6) { s.int("swapMonth", 0..999_999); s.int("swapCount", 0..3) }
        return Settings(
            countryCode = country,
            theme = s.enum("theme"),
            reminderOn = s.bool("reminderOn"),
            reminderMinute = s.int("reminderMinute", 0 until 24 * 60),
            reminderAsked = s.bool("reminderAsked"),
            place = s.enum("place"),
            goalKind = goal.enum("kind"),
            goalName = name,
            goalMinor = goal.long("amountMinor", 0..MAX_MINOR),
            celebrated = s.texts("celebrated"),
            helpShownOn = s.int("helpShownOn", -100..366),
            shareAmount = if (version >= 2) s.bool("shareAmount") else false,
            shareColor = if (version >= 2) s.enum("shareColor") else CardColor.GREEN,
            vibration = if (version >= 3) s.bool("vibration") else true,
            shareUsage = if (version < 5 || (s.has("shareUsage") && s.isNull("shareUsage"))) null else s.bool("shareUsage"),
            counted = if (version >= 5) s.texts("counted") else emptySet(),
            lostStreakOn = if (version >= 5) s.int("lostStreakOn", -1..366) else -1,
            ownPlan = if (version >= 7) s.int("ownPlan", 0..CUSTOM_MAX) else 0,
        )
    }

    // JSONObject turns "5" or 5.7 into 5 by itself. These helpers accept only the exact type.

    private fun bad(what: String): Nothing = throw BadBackupException("Wrong value: $what")
    private fun check(ok: Boolean, what: String) { if (!ok) bad(what) }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.text(key: String): String = get(key) as? String ?: bad(key)
    private fun JSONObject.texts(key: String): Set<String> = getJSONArray(key).let { list -> (0 until list.length()).map { list.get(it) as? String ?: bad(key) }.toSet() }
    private fun JSONObject.bool(key: String): Boolean = get(key) as? Boolean ?: bad(key)
    private fun JSONObject.long(key: String, allowed: LongRange): Long {
        val value = when (val v = get(key)) { is Int -> v.toLong(); is Long -> v; else -> bad(key) }
        return if (value in allowed) value else bad(key)
    }
    private fun JSONObject.int(key: String, allowed: IntRange): Int = long(key, allowed.first.toLong()..allowed.last.toLong()).toInt()
    private inline fun <reified T : Enum<T>> JSONObject.enum(key: String): T {
        val name = text(key)
        return enumValues<T>().firstOrNull { it.name == name } ?: bad(key)
    }
}
