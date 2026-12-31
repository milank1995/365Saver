package com.saver365.app.ui

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.saver365.app.data.ThemeMode

/** What a text or an icon stands on. Pages are always dark; only sheets, dialogs and the menu follow the theme. */
enum class Ground { PAGE, LIGHT_SHEET, DARK_SHEET }

val LocalGround = staticCompositionLocalOf { Ground.PAGE }

/** The dark green behind every page, and the dark text on white buttons. */
val Night = Color(0xFF0D2A22)

private val Page = darkColorScheme(
    primary = Color(0xFFA9E0CD), onPrimary = Night,
    primaryContainer = Color(0x33A9E0CD), onPrimaryContainer = Color.White,
    secondaryContainer = Color(0x33A9E0CD), onSecondaryContainer = Color.White,
    background = Night, onBackground = Color.White,
    // White 8%: the flat boxes.
    surface = Color(0x14FFFFFF), onSurface = Color.White,
    surfaceVariant = Color(0x1CFFFFFF), onSurfaceVariant = Color(0xFFC3D8D0),
    surfaceContainerLow = Color(0xFF14322A), surfaceContainer = Color(0xFF14322A), surfaceContainerHigh = Color(0xFF14322A),
    surfaceContainerHighest = Color(0xFF1D3F35),
    outline = Color(0xFFC3D8D0), outlineVariant = Color(0x2EFFFFFF),
)

private val LightSheet = lightColorScheme(
    primary = Color(0xFF1F6652), onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEBE5), onPrimaryContainer = Color(0xFF12201B),
    secondaryContainer = Color(0xFFDDEBE5), onSecondaryContainer = Color(0xFF1F6652),
    background = Color.White, onBackground = Color(0xFF1A1D1C),
    surface = Color.White, onSurface = Color(0xFF1A1D1C),
    surfaceVariant = Color(0xFFF3F6F5), onSurfaceVariant = Color(0xFF5F6664),
    surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF3F6F5),
    outline = Color(0xFF5F6664), outlineVariant = Color(0xFFE1E4E3),
)

private val DarkSheet = darkColorScheme(
    primary = Color(0xFF86C5B1), onPrimary = Color(0xFF12201B),
    primaryContainer = Color(0xFF274239), onPrimaryContainer = Color(0xFFECEEED),
    secondaryContainer = Color(0xFF274239), onSecondaryContainer = Color(0xFF86C5B1),
    background = Color(0xFF14322A), onBackground = Color(0xFFECEEED),
    surface = Color(0xFF14322A), onSurface = Color(0xFFECEEED),
    surfaceVariant = Color(0xFF274239), onSurfaceVariant = Color(0xFFA4ACAA),
    surfaceContainerLow = Color(0xFF14322A), surfaceContainer = Color(0xFF14322A), surfaceContainerHigh = Color(0xFF1D3F35),
    surfaceContainerHighest = Color(0xFF1D3F35),
    outline = Color(0xFFA4ACAA), outlineVariant = Color(0x24FFFFFF),
)

private val Texts = Typography(bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp))

/** Colours of the sheets, the dialogs and the menu. Pages are inside [PageTheme]. */
@Composable
fun SaverTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val bars = WindowCompat.getInsetsController(window, view)
            // The pages below the bars are dark in both themes.
            bars.isAppearanceLightStatusBars = false
            bars.isAppearanceLightNavigationBars = false
            if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        }
    }
    CompositionLocalProvider(LocalGround provides if (dark) Ground.DARK_SHEET else Ground.LIGHT_SHEET) {
        MaterialTheme(colorScheme = if (dark) DarkSheet else LightSheet, typography = Texts, content = content)
    }
}

@Composable
fun PageTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGround provides Ground.PAGE, LocalContentColor provides Color.White) {
        MaterialTheme(colorScheme = Page, typography = Texts, content = content)
    }
}
