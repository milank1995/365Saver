package com.saver365.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.saver365.app.data.ThemeMode

private val Light = lightColorScheme(
    primary = Color(0xFF1F6652), onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEBE5), onPrimaryContainer = Color(0xFF12201B),
    secondaryContainer = Color(0xFFDDEBE5), onSecondaryContainer = Color(0xFF1F6652),
    background = Color.White, onBackground = Color(0xFF1A1D1C),
    surface = Color.White, onSurface = Color(0xFF1A1D1C),
    surfaceVariant = Color(0xFFF5F6F6), onSurfaceVariant = Color(0xFF5F6664),
    surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF5F6F6),
    outline = Color(0xFF5F6664), outlineVariant = Color(0xFFE1E4E3),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF86C5B1), onPrimary = Color(0xFF12201B),
    primaryContainer = Color(0xFF274239), onPrimaryContainer = Color(0xFFECEEED),
    secondaryContainer = Color(0xFF274239), onSecondaryContainer = Color(0xFF86C5B1),
    background = Color(0xFF161918), onBackground = Color(0xFFECEEED),
    surface = Color(0xFF161918), onSurface = Color(0xFFECEEED),
    surfaceVariant = Color(0xFF202423), onSurfaceVariant = Color(0xFFA4ACAA),
    surfaceContainerLow = Color(0xFF161918), surfaceContainer = Color(0xFF161918), surfaceContainerHigh = Color(0xFF202423),
    surfaceContainerHighest = Color(0xFF202423),
    outline = Color(0xFFA4ACAA), outlineVariant = Color(0xFF343A38),
)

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
            val bars = WindowCompat.getInsetsController((view.context as Activity).window, view)
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
    }
}
