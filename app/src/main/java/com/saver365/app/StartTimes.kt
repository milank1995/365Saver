package com.saver365.app

import android.os.Process
import android.os.SystemClock
import android.util.Log

/** The parts of a start in the log, in milliseconds since the process began: `adb logcat -s Start365`. Silent in the release build. */
object StartTimes {
    fun mark(part: String) {
        if (!BuildConfig.REAL_ADS) Log.i("Start365", "${SystemClock.uptimeMillis() - Process.getStartUptimeMillis()} $part")
    }
}
