package com.saver365.app.ads

import com.saver365.app.growth.AdsConfig
import com.saver365.app.growth.BannerPlace

/** How the app was opened. BACK: it was still in memory, or Android brings back the page from before. */
enum class OpenedFrom { ICON, REMINDER, WIDGET, BACK }

/** The ads that can appear while the app is open. When there is none, nothing of Google's ads SDK is touched. */
data class AdPlan(val banner: Boolean, val video: Boolean, val splash: Boolean) { val any: Boolean get() = banner || video || splash }

private val NoAds = AdPlan(banner = false, video = false, splash = false)

fun bannerPlaces(ads: AdsConfig): List<BannerPlace> = listOf(ads.today, ads.calendar, ads.progress, ads.goal, ads.settings)

/** Main switch, then the switch of the kind, then the switch of the place. [savedDays] is null while there is no challenge. */
fun adPlan(ads: AdsConfig, savedDays: Int?, cap: Cap, from: OpenedFrom, splashAdsToday: Int, skipDays: Boolean = false): AdPlan {
    fun enough(days: Int) = skipDays || savedDays!! >= days
    if (savedDays == null || !ads.adsEnabled || cap == Cap.HARD || !enough(ads.minSavedDays)) return NoAds
    val splash = ads.splash
    return AdPlan(
        banner = ads.bannersEnabled && cap == Cap.NONE && bannerPlaces(ads).any { it.enabled },
        video = ads.rewardedEnabled && ads.smallerAmount.enabled && ads.smallerAmount.maxPerDay > 0,
        splash = ads.appOpenEnabled && splash.enabled && cap == Cap.NONE && enough(splash.minSavedDays) && splashAdsToday < splash.maxPerDay && when (from) {
            OpenedFrom.ICON -> true
            OpenedFrom.REMINDER -> !splash.skipFromReminder
            OpenedFrom.WIDGET -> !splash.skipFromWidget
            OpenedFrom.BACK -> false
        },
    )
}
