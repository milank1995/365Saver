package com.saver365.app.ui

import android.app.UiModeManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.tappableElementIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.saver365.app.data.ThemeMode

private val Texts = Typography(bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp))

/** Whether the app is dark now, by its own setting or by that of the phone. */
val LocalDark = staticCompositionLocalOf { true }

/** The line for swipes at the bottom of the screen is hidden, so that an ad can touch the edge. Every window has to say so again, see [BarIcons]. */
val LocalLineHidden = staticCompositionLocalOf { false }

/** True for a phone that is used with swipes. With three buttons the buttons always stay. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun hasGestureLine(): Boolean {
    val density = LocalDensity.current
    // The buttons can be tapped, the line cannot. Nothing is known before the first insets arrive.
    return WindowInsets.navigationBarsIgnoringVisibility.getBottom(density) > 0 && WindowInsets.tappableElementIgnoringVisibility.getBottom(density) == 0
}

/**
 * What Android's buttons or the line take at the bottom. It is decided and not measured: Android needs about half a second to hide the line and
 * shows it again for a moment when the app comes back, and nothing on the page may move with that. Use this and never `navigationBars`.
 */
@OptIn(ExperimentalLayoutApi::class)
val bottomBar: WindowInsets @Composable get() = if (LocalLineHidden.current) WindowInsets(0) else WindowInsets.navigationBarsIgnoringVisibility

@Composable
fun Modifier.bottomBarPadding(): Modifier = windowInsetsPadding(bottomBar)

/** Outside of a page, so in the sheets and the dialogs. [covered] is true while something dark lies over the page. */
@Composable
fun SaverTheme(mode: ThemeMode, covered: Boolean, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    BarIcons(top = dark || covered, bottom = dark || covered)
    CompositionLocalProvider(LocalDark provides dark) { Ground(if (dark) DarkSheet else LightSheet, content) }
}

/**
 * The icons of Android's two bars, light or dark. Every window has its own: the page, a sheet, a dialog. Without this a window follows
 * the theme of the phone and not that of the app. Android may set them again when its own theme changes or another app was in front.
 */
@Composable
fun BarIcons(top: Boolean, bottom: Boolean) {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: LocalActivity.current?.window ?: return
    val uiMode = LocalConfiguration.current.uiMode
    val set = {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = !top
        bars.isAppearanceLightNavigationBars = !bottom
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
    }
    val lineHidden = LocalLineHidden.current
    DisposableEffect(window, lineHidden) {
        val bars = WindowCompat.getInsetsController(window, view)
        if (lineHidden) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.navigationBars())
        } else bars.show(WindowInsetsCompat.Type.navigationBars())
        onDispose { }
    }
    LaunchedEffect(uiMode) { set() }
    SideEffect { set() }
    LifecycleResumeEffect(top, bottom) {
        set()
        onPauseOrDispose {}
    }
}

/** A page. The main card and the celebration are [dark] in both themes. */
@Composable
fun PageTheme(dark: Boolean = LocalDark.current, content: @Composable () -> Unit) = Ground(if (dark) DarkPage else LightPage, content)

@Composable
private fun Ground(palette: Palette, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPalette provides palette, LocalContentColor provides palette.scheme.onSurface) {
        MaterialTheme(colorScheme = palette.scheme, typography = Texts, content = content)
    }

/** Tells Android the theme of the app, so that its next start does not flash in the colour of the phone's theme. */
@Composable
fun TellAndroid(mode: ThemeMode) {
    val context = LocalContext.current
    LaunchedEffect(mode) {
        if (Build.VERSION.SDK_INT < 31) return@LaunchedEffect
        context.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
            when (mode) {
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }
}
