package com.saver365.app.growth

import com.saver365.app.data.Settings

/** The EEA with the parts of its countries that have their own code, the United Kingdom and Switzerland. There nothing is shared until the user switches it on. */
private val AskFirst = setOf(
    "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT", "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE",
    "IS", "LI", "NO", "GB", "CH", "AX", "GF", "GP", "MQ", "MF", "RE", "YT",
)

/** What the user chose, or the default for the region of the phone and the country picked in the app. */
fun sharesUsage(settings: Settings, phoneCountry: String): Boolean =
    settings.shareUsage ?: (phoneCountry.uppercase() !in AskFirst && settings.countryCode !in AskFirst)
