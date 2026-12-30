package com.saver365.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.saver365.app.data.GoalKind
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.DOUBLE_MAX
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.Place
import java.time.Month

/** Set by [SaverTheme], because the user can choose a theme that differs from the phone. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * Six calm colours. Each one stands for something: green is saved money and the main buttons,
 * orange is the streak and pending days. The functions below fix the colour of places, goals, months and plans.
 */
enum class Accent(private val light: Color, private val dark: Color) {
    GREEN(Color(0xFF1F6652), Color(0xFF86C5B1)),
    ORANGE(Color(0xFFB85C12), Color(0xFFF0A765)),
    BLUE(Color(0xFF2868A8), Color(0xFF8DBBE8)),
    ROSE(Color(0xFFB23F5C), Color(0xFFEE9BAE)),
    VIOLET(Color(0xFF6253A3), Color(0xFFB8ABEA)),
    TEAL(Color(0xFF0F7480), Color(0xFF7CCBD3)),
    ;

    val color: Color @Composable get() = if (LocalDarkTheme.current) dark else light

    /** A soft background in this colour. */
    @Composable
    fun tint(strength: Float = .13f): Color = color.copy(alpha = strength).compositeOver(colors.surface)
}

fun accentOf(place: Place): Accent = when (place) {
    Place.BANK -> Accent.BLUE
    Place.UPI -> Accent.VIOLET
    Place.CASH -> Accent.GREEN
    Place.OTHER -> Accent.TEAL
}

fun accentOf(goal: GoalKind): Accent = when (goal) {
    GoalKind.PHONE -> Accent.BLUE
    GoalKind.TRIP -> Accent.TEAL
    GoalKind.BIKE, GoalKind.OTHER -> Accent.ORANGE
    GoalKind.HOME -> Accent.GREEN
    GoalKind.STUDY -> Accent.VIOLET
    GoalKind.WEDDING, GoalKind.SAFE -> Accent.ROSE
}

fun accentOf(month: Month): Accent = when (month) {
    Month.JANUARY, Month.JULY -> Accent.BLUE
    Month.FEBRUARY, Month.OCTOBER -> Accent.ROSE
    Month.MARCH, Month.AUGUST -> Accent.GREEN
    Month.APRIL, Month.SEPTEMBER -> Accent.ORANGE
    Month.MAY, Month.DECEMBER -> Accent.TEAL
    Month.JUNE, Month.NOVEMBER -> Accent.VIOLET
}

/** Null stands for the user's own maximum. */
fun accentOfPlan(maxUnits: Int?): Accent = when (maxUnits) {
    LIGHT_MAX -> Accent.BLUE
    BASE_MAX -> Accent.GREEN
    DOUBLE_MAX -> Accent.ORANGE
    else -> Accent.VIOLET
}
