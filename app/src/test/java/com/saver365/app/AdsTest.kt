package com.saver365.app

import com.google.android.gms.ads.AdRequest
import com.saver365.app.ads.answerOf
import com.saver365.app.ads.bannerOpen
import com.saver365.app.ads.waitAfter
import com.saver365.app.growth.BannerResult
import com.saver365.app.growth.AdsConfig
import com.saver365.app.ui.Screen
import com.saver365.app.ui.bannerEntry
import com.saver365.app.store.UpdateStep
import com.saver365.app.store.mayAskForReview
import com.saver365.app.store.updateStep
import org.junit.Assert.assertEquals
import org.junit.Test

class AdsTest {
    @Test fun onlyTheFiveMainPagesCanHaveABanner() = assertEquals(
        setOf(Screen.TODAY, Screen.CALENDAR, Screen.PROGRESS, Screen.GOAL, Screen.SETTINGS), Screen.entries.filter { bannerEntry(AdsConfig(), it) != null }.toSet(),
    )

    @Test fun waitsLongerAfterEveryRefusal() =
        assertEquals(listOf(30L, 60L, 120L, 240L, 600L, 600L), (1..6).map { waitAfter(it) / 1000 })

    @Test fun aBusyPageOnlyGivesTheSpaceUp() {
        assertEquals("comes back on a quiet page", true, bannerOpen(open = false, wanted = true, busy = false))
        assertEquals("waits on a busy one", false, bannerOpen(open = false, wanted = true, busy = true))
        assertEquals("stays", true, bannerOpen(open = true, wanted = true, busy = true))
        assertEquals("no ad, no space", listOf(false, false), listOf(true, false).map { bannerOpen(open = true, wanted = false, busy = it) })
    }

    @Test fun ratingQuestionOnceInSixtyDays() {
        assertEquals(listOf(true, false, false, true, true), listOf(-1L, 20_000L, 19_941L, 19_940L, 20_001L).map { mayAskForReview(20_000, it, 60) })
    }

    @Test fun updates() {
        fun step(must: Boolean = false, available: Boolean = true, running: Boolean = false, downloaded: Boolean = false, offered: Int = 0, inSetup: Boolean = false) =
            updateStep(must, available, running, canDemand = true, canOffer = true, downloaded, version = 9, offered, inSetup)
        assertEquals(UpdateStep.OFFER, step())
        assertEquals("Offered once per version", UpdateStep.NOTHING, step(offered = 9))
        assertEquals("Not in the setup", UpdateStep.NOTHING, step(inSetup = true))
        assertEquals(UpdateStep.DEMAND, step(must = true, offered = 9))
        assertEquals("Left and opened again", UpdateStep.DEMAND, step(must = true, available = false, running = true))
        assertEquals(UpdateStep.INSTALL, step(available = false, downloaded = true))
        assertEquals("Google Play has nothing newer", UpdateStep.NOTHING, step(must = true, available = false))
    }

    @Test fun noAdIsNotAnError() {
        assertEquals(BannerResult.EMPTY, answerOf(AdRequest.ERROR_CODE_NO_FILL))
        assertEquals(BannerResult.ERROR, answerOf(AdRequest.ERROR_CODE_NETWORK_ERROR))
        assertEquals(BannerResult.ERROR, answerOf(AdRequest.ERROR_CODE_INVALID_REQUEST))
    }
}
