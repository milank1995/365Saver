package com.saver365.app

import com.google.android.gms.ads.AdRequest
import com.saver365.app.ads.FIRST_RETRY_MS
import com.saver365.app.ads.answerOf
import com.saver365.app.ads.nextWait
import com.saver365.app.growth.BannerResult
import com.saver365.app.growth.Remote
import com.saver365.app.ui.Screen
import com.saver365.app.ui.bannerKey
import org.junit.Assert.assertEquals
import org.junit.Test

class AdsTest {
    @Test fun withoutRemoteConfigThereAreNoAds() {
        assertEquals(false, Remote.ADS_ENABLED.default)
        assertEquals(7L, Remote.ADS_MIN_SAVED_DAYS.default)
        assertEquals(0L, Remote.UPDATE_MIN_VERSION.default)
    }

    @Test fun onlyTheFiveMainPagesCanHaveABanner() = assertEquals(
        setOf(Screen.TODAY, Screen.CALENDAR, Screen.PROGRESS, Screen.GOAL, Screen.SETTINGS), Screen.entries.filter { bannerKey(it) != null }.toSet(),
    )

    @Test fun waitsLongerAfterEveryRefusal() =
        assertEquals(listOf(60L, 120L, 240L, 480L, 960L, 960L), generateSequence(FIRST_RETRY_MS) { nextWait(it) }.take(6).map { it / 1000 }.toList())

    @Test fun noAdIsNotAnError() {
        assertEquals(BannerResult.EMPTY, answerOf(AdRequest.ERROR_CODE_NO_FILL))
        assertEquals(BannerResult.ERROR, answerOf(AdRequest.ERROR_CODE_NETWORK_ERROR))
        assertEquals(BannerResult.ERROR, answerOf(AdRequest.ERROR_CODE_INVALID_REQUEST))
    }
}
