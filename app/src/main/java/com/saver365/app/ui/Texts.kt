package com.saver365.app.ui

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.saver365.app.withLanguage
import java.util.Locale

/** The app's texts in the language on screen. */
val LocalTexts = staticCompositionLocalOf<Resources> { error("Wrap the content in ProvideTexts") }

/**
 * Shows everything inside in the [picked] language, or in the one Android has stored for the app.
 * Only the texts are drawn again. Nothing restarts, so nothing blinks.
 */
@Composable
fun ProvideTexts(configuration: Configuration, picked: String?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val shown = remember(configuration, picked) { configuration.withLanguage(picked) }
    val texts = remember(shown) { context.createConfigurationContext(shown).resources }
    CompositionLocalProvider(LocalConfiguration provides shown, LocalTexts provides texts, content = content)
}

// The screens use these instead of the Compose versions, which only follow the language stored by Android.

@Composable
fun stringResource(@StringRes id: Int): String = LocalTexts.current.getString(id)

@Composable
fun stringResource(@StringRes id: Int, vararg args: Any): String = LocalTexts.current.getString(id, *args)

/** For texts that say "1 day" but "2 days". */
@Composable
fun countResource(@PluralsRes id: Int, count: Int): String = countResource(id, count, count.toString())

/** [count] is the number next to the noun, [args] is everything that the text shows. */
@Composable
fun countResource(@PluralsRes id: Int, count: Int, vararg args: Any): String = LocalTexts.current.getQuantityString(id, count, *args)

@Composable
fun textLocale(): Locale = LocalTexts.current.configuration.locales[0]
