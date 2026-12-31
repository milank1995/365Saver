package com.saver365.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.saver365.app.data.GoalKind
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.DOUBLE_MAX
import com.saver365.app.logic.LIGHT_MAX
import com.saver365.app.logic.Place
import java.time.Month

/**
 * Six calm colours. Each one stands for something: green is saved money and the main buttons,
 * orange is the streak and pending days. The functions below fix the colour of places, goals, months and plans.
 * [glow] is the light behind the header of a page.
 */
enum class Accent(private val page: Color, private val light: Color, private val dark: Color, val glow: Color, private val palePage: Color = light) {
    GREEN(Color(0xFFA9E0CD), Color(0xFF1F6652), Color(0xFF86C5B1), Color(0xFF2F8F70)),
    ORANGE(Color(0xFFFFC78F), Color(0xFFB85C12), Color(0xFFF0A765), Color(0xFFB8622A), palePage = Color(0xFFA8520D)),
    BLUE(Color(0xFFA9D2F7), Color(0xFF2868A8), Color(0xFF8DBBE8), Color(0xFF2F74B8)),
    ROSE(Color(0xFFFFB3C4), Color(0xFFB23F5C), Color(0xFFEE9BAE), Color(0xFFA83C5C)),
    VIOLET(Color(0xFFCFC3FF), Color(0xFF6253A3), Color(0xFFB8ABEA), Color(0xFF6654B0)),
    TEAL(Color(0xFF98E2E8), Color(0xFF0F7480), Color(0xFF7CCBD3), Color(0xFF17808C)),
    ;

    val color: Color
        @Composable get() = when (palette.tone) {
            Tone.DARK_PAGE -> page
            Tone.LIGHT_PAGE -> palePage
            Tone.LIGHT_SHEET -> light
            Tone.DARK_SHEET -> dark
        }

    /** A soft background in this colour. On a dark page the glow shines through it. */
    @Composable
    fun tint(strength: Float = if (palette.tone == Tone.DARK_PAGE) .2f else .13f): Color =
        if (palette.tone == Tone.DARK_PAGE) color.copy(alpha = strength) else color.copy(alpha = strength).compositeOver(colors.surface)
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
