package com.saver365.app.growth

import org.json.JSONObject

/** The JSON settings in Firebase Remote Config. What they hold is described in design/GROWTH_SPEC.md. */
enum class Remote(val key: String) { ADS("ads_config"), APP("app_config"), ANNOUNCEMENT("announcement_config"), STRICT("strict_online") }

/** Ad units of any other account are ignored. */
const val OWN_UNITS = "ca-app-pub-8262479902787896/"
private const val MAIN_BANNER = OWN_UNITS + "5301191732"

data class ClickCap(val enabled: Boolean = true, val softLimit: Int = 2, val hardLimit: Int = 3)

/** The banner of one page. Pages with the same [unitId] share one banner. [hideWhenEmpty]: without an ad the page gets the space. */
data class BannerPlace(val enabled: Boolean = true, val unitId: String = MAIN_BANNER, val shimmer: Boolean = true, val hideWhenEmpty: Boolean = true)

data class RewardedPlace(val enabled: Boolean = true, val unitId: String = OWN_UNITS + "8815620282", val maxPerDay: Int = 1)

data class AppOpenPlace(
    val enabled: Boolean = false, val unitId: String = OWN_UNITS + "1361946723", val minSavedDays: Int = 14, val maxPerDay: Int = 1,
    val loadTimeoutMs: Int = 5000, val skipFromReminder: Boolean = true, val skipFromWidget: Boolean = true,
)

data class AdsConfig(
    val adsEnabled: Boolean = false, val bannersEnabled: Boolean = true, val rewardedEnabled: Boolean = true, val appOpenEnabled: Boolean = false,
    val minSavedDays: Int = 7, val clickCap: ClickCap = ClickCap(),
    val today: BannerPlace = BannerPlace(enabled = false), val calendar: BannerPlace = BannerPlace(), val progress: BannerPlace = BannerPlace(),
    val goal: BannerPlace = BannerPlace(), val settings: BannerPlace = BannerPlace(),
    val smallerAmount: RewardedPlace = RewardedPlace(), val splash: AppOpenPlace = AppOpenPlace(),
)

data class AppConfig(
    val supportEmail: String = "application.smart.developer@gmail.com", val minVersionCode: Int = 0,
    val reviewEnabled: Boolean = true, val reviewMinStreak: Int = 7, val reviewCooldownDays: Int = 60,
)

/** One text in the three languages of the app, by language tag. */
data class RemoteText(val byLanguage: Map<String, String> = emptyMap()) {
    /** In English when there is nothing in [language]. */
    fun of(language: String): String = byLanguage[language].orEmpty().ifEmpty { byLanguage["en"].orEmpty() }
}

data class Announcement(val active: Boolean = false, val id: String = "2027-01", val title: RemoteText = RemoteText(), val message: RemoteText = RemoteText())

enum class StrictMode(override val id: String) : Name { MEDIUM("medium"), HARD("hard") }

data class StrictOnline(val enabled: Boolean = false, val mode: StrictMode = StrictMode.MEDIUM, val offlineDaysAllowed: Int = 3, val graceSeconds: Int = 10)

/** Everything that can be changed from Firebase. The defaults are those of `design/remote-config`; a test compares them. */
data class RemoteValues(
    val ads: AdsConfig = AdsConfig(), val app: AppConfig = AppConfig(), val announcement: Announcement = Announcement(), val strict: StrictOnline = StrictOnline(),
) {
    companion object {
        /** [text] gives the JSON of a setting, or null without one. What cannot be read keeps its default. */
        fun read(text: (Remote) -> String?): RemoteValues {
            fun part(key: Remote) = Part(runCatching { JSONObject(text(key)!!) }.getOrNull())
            return RemoteValues(adsOf(part(Remote.ADS)), appOf(part(Remote.APP)), announcementOf(part(Remote.ANNOUNCEMENT)), strictOf(part(Remote.STRICT)))
        }
    }
}

/** One JSON object. A missing key or a value of the wrong kind gives the default, a number outside of its range the nearest allowed one. */
private class Part(private val json: JSONObject?) {
    private fun value(key: String): Any? = json?.opt(key)
    fun part(key: String) = Part(value(key) as? JSONObject)
    fun flag(key: String, default: Boolean) = value(key) as? Boolean ?: default
    fun text(key: String): String? = (value(key) as? String)?.trim()
    fun number(key: String, default: Int, range: IntRange): Int {
        val number = (value(key) as? Number)?.toDouble() ?: return default
        return if (number % 1.0 == 0.0) number.coerceIn(range.first.toDouble(), range.last.toDouble()).toInt() else default
    }
    fun unit(default: String): String = text("unit_id")?.takeIf { it.startsWith(OWN_UNITS) && it.length > OWN_UNITS.length } ?: default
}

private val Days = 0..365
private val PerDay = 0..20

private fun adsOf(p: Part): AdsConfig {
    val d = AdsConfig()
    fun banner(key: String, default: BannerPlace) = p.part(key).let {
        BannerPlace(it.flag("enabled", default.enabled), it.unit(default.unitId), it.flag("shimmer", default.shimmer), it.flag("hide_when_empty", default.hideWhenEmpty))
    }
    val cap = p.part("click_cap")
    val video = p.part("smaller_amount_rewarded")
    val splash = p.part("splash_appopen")
    return AdsConfig(
        p.flag("ads_enabled", d.adsEnabled), p.flag("banner_ads_enabled", d.bannersEnabled), p.flag("rewarded_ads_enabled", d.rewardedEnabled),
        p.flag("app_open_ads_enabled", d.appOpenEnabled), p.number("min_saved_days", d.minSavedDays, Days),
        ClickCap(cap.flag("enabled", d.clickCap.enabled), cap.number("soft_limit", d.clickCap.softLimit, 1..100), cap.number("hard_limit", d.clickCap.hardLimit, 1..100)),
        banner("today_bottom_banner", d.today), banner("calendar_bottom_banner", d.calendar), banner("progress_bottom_banner", d.progress),
        banner("goal_bottom_banner", d.goal), banner("setting_bottom_banner", d.settings),
        RewardedPlace(video.flag("enabled", d.smallerAmount.enabled), video.unit(d.smallerAmount.unitId), video.number("max_per_day", d.smallerAmount.maxPerDay, PerDay)),
        AppOpenPlace(
            splash.flag("enabled", d.splash.enabled), splash.unit(d.splash.unitId), splash.number("min_saved_days", d.splash.minSavedDays, Days),
            splash.number("max_per_day", d.splash.maxPerDay, PerDay), splash.number("load_timeout_ms", d.splash.loadTimeoutMs, 0..10_000),
            splash.flag("skip_from_reminder", d.splash.skipFromReminder), splash.flag("skip_from_widget", d.splash.skipFromWidget),
        ),
    )
}

private fun appOf(p: Part): AppConfig {
    val d = AppConfig()
    return AppConfig(
        p.text("support_email")?.takeIf { "@" in it } ?: d.supportEmail, p.number("min_version_code", d.minVersionCode, 0..Int.MAX_VALUE),
        p.flag("review_enabled", d.reviewEnabled), p.number("review_min_streak", d.reviewMinStreak, 1..365), p.number("review_cooldown_days", d.reviewCooldownDays, Days),
    )
}

private fun announcementOf(p: Part): Announcement {
    val d = Announcement()
    fun text(key: String) = p.part(key).let { part -> RemoteText(listOf("en", "hi", "hi-Latn").associateWith { part.text(it).orEmpty().take(1000) }.filterValues { it.isNotEmpty() }) }
    return Announcement(p.flag("active", d.active), p.text("id").orEmpty().ifEmpty { d.id }, text("title"), text("message"))
}

private fun strictOf(p: Part): StrictOnline {
    val d = StrictOnline()
    val mode = StrictMode.entries.find { it.id == p.text("mode") } ?: d.mode
    return StrictOnline(p.flag("enabled", d.enabled), mode, p.number("offline_days_allowed", d.offlineDaysAllowed, Days), p.number("grace_seconds", d.graceSeconds, 0..60))
}
