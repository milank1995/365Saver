package com.saver365.app.ads

import com.saver365.app.growth.ClickCap

/** SOFT: no banner and no ad at the start. HARD: no ads at all. */
enum class Cap { NONE, SOFT, HARD }

private const val HOUR = 3_600_000L

/** [clicks] of today, the last one at [last]. A last click in the future comes from a wrong clock and does not hide anything. */
fun capOf(limits: ClickCap, clicks: Int, last: Long, now: Long): Cap = when {
    !limits.enabled || clicks == 0 -> Cap.NONE
    clicks >= limits.hardLimit -> Cap.HARD
    clicks >= limits.softLimit && now - last in 0 until HOUR -> Cap.SOFT
    else -> Cap.NONE
}
