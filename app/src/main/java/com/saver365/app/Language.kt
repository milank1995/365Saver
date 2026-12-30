package com.saver365.app

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.ContextCompat
import java.util.Locale

/** The same settings with another language. */
fun Configuration.withLanguage(tag: String?): Configuration {
    val copy = Configuration(this)
    if (tag != null) copy.setLocale(Locale.forLanguageTag(tag))
    return copy
}

/** For texts outside the screens (notification, widget), in the language the user picked last. */
fun Context.inAppLanguage(): Context {
    val picked = (applicationContext as SaverApp).pickedLanguage
    val base = ContextCompat.getContextForLanguage(this)
    return if (picked == null) base else base.createConfigurationContext(base.resources.configuration.withLanguage(picked))
}
