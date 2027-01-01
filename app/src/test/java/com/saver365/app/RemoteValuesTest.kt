package com.saver365.app

import com.saver365.app.ads.AdPlan
import com.saver365.app.ads.Cap
import com.saver365.app.ads.OpenedFrom
import com.saver365.app.ads.adPlan
import com.saver365.app.ads.capOf
import com.saver365.app.growth.*
import com.saver365.app.online.mustAsk
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RemoteValuesTest {
    private val files = Remote.entries.associateWith { File("../design/remote-config/${it.key}.json").readText() }
    private fun read(vararg texts: Pair<Remote, String>) = RemoteValues.read { mapOf(*texts)[it] }
    private fun ads(text: String) = read(Remote.ADS to text).ads

    @Test fun theDefaultsAreTheFilesInFirebase() = assertEquals(RemoteValues(), RemoteValues.read(files::get))

    /** Turns every single value of the files into another one and looks if the app notices. So no key is misspelt or forgotten. */
    @Test fun everyKeyIsRead() {
        fun paths(json: JSONObject, before: List<String> = emptyList()): List<List<String>> =
            json.keys().asSequence().toList().flatMap { key -> json.optJSONObject(key)?.let { paths(it, before + key) } ?: listOf(before + key) }
        var count = 0
        for ((setting, text) in files) for (path in paths(JSONObject(text))) {
            val whole = JSONObject(text)
            val inner = path.dropLast(1).fold(whole) { at, key -> at.getJSONObject(key) }
            inner.put(path.last(), when (val old = inner.get(path.last())) {
                is Boolean -> !old
                is Number -> old.toInt() + 1
                else -> when (path.last()) { "mode" -> "hard"; "unit_id" -> OWN_UNITS + "1"; "support_email" -> "a@b.c"; else -> "new" }
            })
            assertFalse("$setting $path", RemoteValues() == read(setting to whole.toString()))
            count++
        }
        assertEquals(33 + 5 + 8 + 4, count)
    }

    @Test fun whatCannotBeReadKeepsItsDefault() {
        for (bad in listOf("", " ", "null", "[]", "true", "{", "{ \"ads_enabled\": true, \"enabled\": tr", "{}", "not json"))
            assertEquals(bad, RemoteValues(), RemoteValues.read { bad })
        assertEquals(RemoteValues(), RemoteValues.read { null })
        assertEquals(
            RemoteValues(),
            RemoteValues.read {
                """{"ads_enabled":"true","banner_ads_enabled":0,"min_saved_days":"5","click_cap":[2],"today_bottom_banner":true,"calendar_bottom_banner":{"enabled":"no","unit_id":5,"shimmer":null},
                "splash_appopen":{"enabled":1,"load_timeout_ms":2.5,"max_per_day":{}},"min_version_code":"9","review_enabled":null,"support_email":"nobody","active":"yes","id":7,"title":"Hi",
                "message":{"en":5},"enabled":"true","mode":"soft","offline_days_allowed":true,"grace_seconds":[]}"""
            },
        )
    }

    /** One broken setting does not touch the others, and one wrong value not its neighbours. */
    @Test fun eachIsReadOnItsOwn() {
        val values = read(Remote.ADS to "{{{", Remote.APP to """{"min_version_code":9,"review_min_streak":"x","unknown":1}""", Remote.STRICT to """{"enabled":true,"mode":"hard"}""")
        assertEquals(RemoteValues(app = AppConfig(minVersionCode = 9), strict = StrictOnline(true, StrictMode.HARD)), values)
    }

    @Test fun numbersStayInTheirLimits() {
        val a = ads("""{"min_saved_days":-5,"click_cap":{"soft_limit":0,"hard_limit":1e12},"splash_appopen":{"load_timeout_ms":99999999,"min_saved_days":4000}}""")
        assertEquals(listOf(0, 1, 100, 10_000, 365), listOf(a.minSavedDays, a.clickCap.softLimit, a.clickCap.hardLimit, a.splash.loadTimeoutMs, a.splash.minSavedDays))
        val s = read(Remote.STRICT to """{"offline_days_allowed":1000,"grace_seconds":-1}""").strict
        assertEquals(365 to 0, s.offlineDaysAllowed to s.graceSeconds)
        assertEquals(12, ads("""{"min_saved_days":12.0}""").minSavedDays)
    }

    @Test fun onlyOwnAdUnitsCount() {
        fun unit(id: String) = ads("""{"goal_bottom_banner":{"unit_id":"$id"}}""").goal.unitId
        assertEquals(OWN_UNITS + "42", unit(OWN_UNITS + "42"))
        listOf("ca-app-pub-3940256099942544/9214589741", "ca-app-pub-82624799027878960/1", OWN_UNITS, "", "x").forEach { assertEquals(it, BannerPlace().unitId, unit(it)) }
    }

    @Test fun announcementInEnglishWhenALanguageIsMissing() {
        val text = read(Remote.ANNOUNCEMENT to """{"title":{"en":" Hello ","hi":""},"message":{"hi-Latn":"Namaste"}}""").announcement
        assertEquals(listOf("Hello", "Hello", "Namaste", "", ""), listOf(text.title.of("hi"), text.title.of("fr"), text.message.of("hi-Latn"), text.message.of("hi"), text.message.of("en")))
    }

    private val none = AdPlan(banner = false, video = false, splash = false)
    private val on = AdsConfig(adsEnabled = true, appOpenEnabled = true, splash = AppOpenPlace(enabled = true))
    private fun plan(ads: AdsConfig = on, saved: Int? = 20, cap: Cap = Cap.NONE, from: OpenedFrom = OpenedFrom.ICON, shown: Int = 0) = adPlan(ads, saved, cap, from, shown)

    @Test fun anAdNeedsAllThreeSwitches() {
        assertEquals(none, plan(AdsConfig()))
        assertEquals(none, plan(on.copy(adsEnabled = false)))
        assertEquals(AdPlan(true, true, true), plan())
        assertEquals(AdPlan(false, true, true), plan(on.copy(bannersEnabled = false)))
        assertEquals(AdPlan(true, false, true), plan(on.copy(rewardedEnabled = false)))
        assertEquals(AdPlan(true, false, true), plan(on.copy(smallerAmount = RewardedPlace(enabled = false))))
        assertEquals(AdPlan(true, true, false), plan(on.copy(appOpenEnabled = false)))
        assertEquals(AdPlan(true, true, false), plan(on.copy(splash = AppOpenPlace())))
        val off = BannerPlace(enabled = false)
        val noPage = on.copy(today = off, calendar = off, progress = off, goal = off, settings = off)
        assertEquals(AdPlan(false, true, true), plan(noPage))
        assertTrue(plan(noPage.copy(goal = BannerPlace())).banner)
    }

    @Test fun adsWaitForTheSavedDays() {
        assertEquals(listOf(none, none, AdPlan(true, true, false), AdPlan(true, true, false), AdPlan(true, true, true)), listOf(null, 6, 7, 13, 14).map { plan(saved = it) })
    }

    @Test fun theAdAtTheStart() {
        assertEquals(listOf(true, false, false, false), OpenedFrom.entries.map { plan(from = it).splash })
        val always = on.copy(splash = AppOpenPlace(enabled = true, skipFromReminder = false, skipFromWidget = false))
        assertEquals("never on coming back", listOf(true, true, true, false), OpenedFrom.entries.map { plan(always, from = it).splash })
        assertFalse(plan(shown = 1).splash)
        assertTrue(plan(on.copy(splash = AppOpenPlace(enabled = true, maxPerDay = 2)), shown = 1).splash)
        assertEquals(AdPlan(false, true, false), plan(cap = Cap.SOFT))
        assertEquals(none, plan(cap = Cap.HARD))
    }

    @Test fun clickCap() {
        val now = 1_800_000_000_000
        val minute = 60_000L
        fun cap(clicks: Int, ago: Long = 0, limits: ClickCap = ClickCap()) = capOf(limits, clicks, now - ago, now)
        assertEquals(listOf(Cap.NONE, Cap.NONE, Cap.SOFT, Cap.HARD, Cap.HARD), (0..4).map { cap(it) })
        assertEquals("one hour", listOf(Cap.SOFT, Cap.NONE), listOf(59 * minute, 60 * minute).map { cap(2, it) })
        assertEquals("until the next day", Cap.HARD, cap(3, 600 * minute))
        assertEquals("clock set back", Cap.NONE, cap(2, -minute))
        assertEquals(Cap.NONE, cap(9, limits = ClickCap(enabled = false)))
    }

    @Test fun offlineDays() {
        val now = 1_800_000_000_000
        val day = 86_400_000L
        val medium = StrictOnline(true, StrictMode.MEDIUM, 3)
        fun ask(strict: StrictOnline, last: Long, online: Boolean = false) = mustAsk(strict, online, last, now)
        assertFalse(ask(StrictOnline(), now - 100 * day))
        assertFalse(ask(StrictOnline(mode = StrictMode.HARD), 0))
        assertEquals(listOf(false, false, true, true), listOf(0, 3 * day - 1, 3 * day, 100 * day).map { ask(medium, now - it) })
        assertFalse("not known", ask(medium, 0))
        assertFalse("clock set back", ask(medium, now + 50 * day))
        assertTrue(ask(medium.copy(offlineDaysAllowed = 0), now))
        listOf(0, now, now + day).forEach { assertTrue(ask(StrictOnline(true, StrictMode.HARD), it)) }
        listOf(medium, medium.copy(mode = StrictMode.HARD)).forEach { assertFalse(ask(it, now - 100 * day, online = true)) }
    }
}
