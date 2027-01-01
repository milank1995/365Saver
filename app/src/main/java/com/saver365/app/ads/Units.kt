package com.saver365.app.ads

import com.saver365.app.BuildConfig

/** The kinds of ads, each with Google's official test unit. */
enum class AdKind(val testUnit: String) {
    BANNER("ca-app-pub-3940256099942544/9214589741"),
    REWARDED("ca-app-pub-3940256099942544/5224354917"),
    APP_OPEN("ca-app-pub-3940256099942544/9257395921"),
}

/** Only the release build asks for real ads. All others ask for test ads, whatever Remote Config says. */
fun unitFor(kind: AdKind, unitId: String): String = if (BuildConfig.REAL_ADS) unitId else kind.testUnit
