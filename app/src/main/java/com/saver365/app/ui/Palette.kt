package com.saver365.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Which of its tones an [Accent] shows. */
enum class Tone { DARK_PAGE, LIGHT_PAGE, DARK_SHEET, LIGHT_SHEET }

/**
 * All colours of the app, once for every ground: the pages and the sheets, each dark and light.
 * The main card of a page always uses [DarkPage], in both themes, because it is always deep green.
 * Screens take their colours from `colors`, [palette] and [Accent], and have none of their own.
 */
@Immutable
class Palette(
    val tone: Tone,
    val scheme: ColorScheme,
    /** Flat boxes, tiles and rows. */
    val box: Color,
    /** The one main button. */
    val button: Color, val onButton: Color, val buttonOff: Color, val onButtonOff: Color, val onErase: Color,
    /** A selected choice, and the small text on it. Without [onChosen] the choice keeps its own colour. */
    val chosen: Color, val onChosen: Color?, val onChosenSoft: Color,
    val switchOff: Color, val knobOn: Color,
    /** The empty part of a slider, a day of the week to come with its number, and an empty month. */
    val track: Color, val later: Color, val onLater: Color, val emptyMonth: Color,
    val menu: Color, val menuLine: Color, val menuIcon: Color,
    val message: Color, val onMessage: Color,
    /** The line around a round colour sample. */
    val sampleLine: Color,
    /** How strong the two lights behind a page are. */
    val firstGlow: Float = 0f, val secondGlow: Float = 0f,
    /** A pale page has boxes with a fine line and a soft shadow. */
    val boxLine: Color? = null,
    /** The first page: the card of today, the cards beside it and the total of a year. The piggy bank keeps its own colours. */
    val gold: Color = Color(0xFFFFC867), val onGold: Color = Color(0xFF3A2600),
    val sideCard: Color = Color(0xFF2B5B4B), val onSideCard: Color = PaleText,
    val goldText: Color = Color(0xFFFFC867),
) {
    val light get() = tone == Tone.LIGHT_PAGE || tone == Tone.LIGHT_SHEET
    val page get() = tone == Tone.LIGHT_PAGE || tone == Tone.DARK_PAGE
}

/** The green of the app icon, and what stands on it. */
val Brand = Color(0xFF1F6652)
val OnBrand = Color.White

/** The dark green behind a dark page. The celebration and the widget have it in both themes. */
val Night = Color(0xFF0D2A22)
private val Mint = Color(0xFFA9E0CD)
private val PaleText = Color(0xFFC3D8D0)
private val DarkSheetGreen = Color(0xFF14322A)

/** Behind an open sheet. */
val Scrim = Color(0x9904120E)

val DarkPage = Palette(
    tone = Tone.DARK_PAGE,
    scheme = darkColorScheme(
        primary = Mint, onPrimary = Night,
        primaryContainer = Color(0x33A9E0CD), onPrimaryContainer = Color.White,
        secondaryContainer = Color(0x33A9E0CD), onSecondaryContainer = Color.White,
        background = Night, onBackground = Color.White,
        // White 8%: the flat boxes.
        surface = Color(0x14FFFFFF), onSurface = Color.White,
        surfaceVariant = Color(0x1CFFFFFF), onSurfaceVariant = PaleText,
        surfaceContainerLow = DarkSheetGreen, surfaceContainer = DarkSheetGreen, surfaceContainerHigh = DarkSheetGreen,
        surfaceContainerHighest = Color(0xFF1D3F35),
        outline = PaleText, outlineVariant = Color(0x2EFFFFFF),
    ),
    box = Color(0x14FFFFFF),
    button = Color.White, onButton = Night, buttonOff = Color(0x24FFFFFF), onButtonOff = Color(0x80FFFFFF), onErase = Color(0xFF2B0B13),
    chosen = Mint, onChosen = Night, onChosenSoft = Color(0xFF174C3D),
    switchOff = Color(0x2EFFFFFF), knobOn = Night,
    track = Color(0x2EFFFFFF), later = Color(0x1CFFFFFF), onLater = Color(0x8AFFFFFF), emptyMonth = Color(0x1CFFFFFF),
    menu = Color(0xFF17392F), menuLine = Color(0x1FFFFFFF), menuIcon = PaleText,
    message = Color.White, onMessage = Night,
    sampleLine = Color(0x40FFFFFF),
    firstGlow = .62f, secondGlow = .5f,
)

val LightPage = Palette(
    tone = Tone.LIGHT_PAGE,
    scheme = lightColorScheme(
        primary = Brand, onPrimary = OnBrand,
        primaryContainer = Color(0xFFDDEBE5), onPrimaryContainer = Color(0xFF12201B),
        secondaryContainer = Color(0xFFDDEBE5), onSecondaryContainer = Brand,
        background = Color(0xFFF0F5F2), onBackground = Color(0xFF14211C),
        surface = Color.White, onSurface = Color(0xFF14211C),
        surfaceVariant = Color.White, onSurfaceVariant = Color(0xFF51605A),
        surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
        surfaceContainerHighest = Color.White,
        outline = Color(0xFF51605A), outlineVariant = Color(0xFFDBE5E0),
    ),
    box = Color.White,
    button = Brand, onButton = OnBrand, buttonOff = Color(0xFFD3DCD8), onButtonOff = Color(0xFF5B6A64), onErase = Color.White,
    chosen = Brand, onChosen = OnBrand, onChosenSoft = OnBrand,
    switchOff = Color(0xFFC3D0CA), knobOn = Color.White,
    track = Color(0xFFD3DFD9), later = Color(0xFFDFE9E5), onLater = Color(0xFF5B6A64), emptyMonth = Color(0xFFD8E3DE),
    menu = Color.White, menuLine = Color(0xFFE1E8E5), menuIcon = Color(0xFF5F6664),
    message = DarkSheetGreen, onMessage = Color.White,
    sampleLine = Color(0x2B000000),
    firstGlow = .24f, secondGlow = .16f, boxLine = Color(0xFFDFE8E4), goldText = Color(0xFF985300),
)

val LightSheet = Palette(
    tone = Tone.LIGHT_SHEET,
    scheme = lightColorScheme(
        primary = Brand, onPrimary = OnBrand,
        primaryContainer = Color(0xFFDDEBE5), onPrimaryContainer = Color(0xFF12201B),
        secondaryContainer = Color(0xFFDDEBE5), onSecondaryContainer = Brand,
        background = Color.White, onBackground = Color(0xFF1A1D1C),
        surface = Color.White, onSurface = Color(0xFF1A1D1C),
        surfaceVariant = Color(0xFFF3F6F5), onSurfaceVariant = Color(0xFF5F6664),
        surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
        surfaceContainerHighest = Color(0xFFF3F6F5),
        outline = Color(0xFF5F6664), outlineVariant = Color(0xFFE1E4E3),
    ),
    box = Color(0xFFF3F6F5),
    button = Brand, onButton = OnBrand, buttonOff = Color(0xFFE1E4E3), onButtonOff = Color(0xFF5F6664), onErase = Color.White,
    chosen = Color.White, onChosen = null, onChosenSoft = Brand,
    switchOff = Color(0xFFE1E4E3), knobOn = Color.White,
    track = Color(0xFFE1E4E3), later = Color(0xFFF3F6F5), onLater = Color(0xFF5F6664), emptyMonth = Color(0xFFF3F6F5),
    menu = Color.White, menuLine = Color(0xFFE1E8E5), menuIcon = Color(0xFF5F6664),
    message = DarkSheetGreen, onMessage = Color.White,
    sampleLine = Color(0x2B000000),
)

val DarkSheet = Palette(
    tone = Tone.DARK_SHEET,
    scheme = darkColorScheme(
        primary = Color(0xFF86C5B1), onPrimary = Color(0xFF12201B),
        primaryContainer = Color(0xFF274239), onPrimaryContainer = Color(0xFFECEEED),
        secondaryContainer = Color(0xFF274239), onSecondaryContainer = Color(0xFF86C5B1),
        background = DarkSheetGreen, onBackground = Color(0xFFECEEED),
        surface = DarkSheetGreen, onSurface = Color(0xFFECEEED),
        surfaceVariant = Color(0xFF274239), onSurfaceVariant = Color(0xFFA4ACAA),
        surfaceContainerLow = DarkSheetGreen, surfaceContainer = DarkSheetGreen, surfaceContainerHigh = Color(0xFF1D3F35),
        surfaceContainerHighest = Color(0xFF1D3F35),
        outline = Color(0xFFA4ACAA), outlineVariant = Color(0x24FFFFFF),
    ),
    box = Color(0xFF274239),
    button = Color(0xFF86C5B1), onButton = Color(0xFF12201B), buttonOff = Color(0x24FFFFFF), onButtonOff = Color(0xFFA4ACAA), onErase = Color(0xFF2B0B13),
    chosen = Mint, onChosen = Night, onChosenSoft = Color(0xFF174C3D),
    switchOff = Color(0x24FFFFFF), knobOn = Color.White,
    track = Color(0x24FFFFFF), later = Color(0xFF274239), onLater = Color(0xFFA4ACAA), emptyMonth = Color(0xFF274239),
    menu = Color(0xFF17392F), menuLine = Color(0x1FFFFFFF), menuIcon = PaleText,
    message = Color.White, onMessage = Night,
    sampleLine = Color(0x40FFFFFF),
)

/** The main card. On a dark page it is glass, on a pale page a deep green one that looks the same. */
class CardColors(
    val base: Color?, val from: Color, val to: Color, val line: Color, val shadow: Color,
    val firstGlow: Float, val secondGlow: Float,
    /** The two cards that seem to lie below it. */
    val near: Color, val far: Color, val leafLine: Color,
)

val DarkCard = CardColors(
    base = null, from = Color(0x30FFFFFF), to = Color(0x12FFFFFF), line = Color(0x38FFFFFF), shadow = Color.Black, firstGlow = 0f, secondGlow = 0f,
    near = Color(0x14FFFFFF), far = Color(0x0CFFFFFF), leafLine = Color(0x30FFFFFF),
)

val LightCard = CardColors(
    base = Color(0xFF12382D), from = Color(0x24FFFFFF), to = Color(0x08FFFFFF), line = Color(0x2EFFFFFF), shadow = Night, firstGlow = .62f, secondGlow = .46f,
    near = Color(0xFF5D8577), far = Color(0xFFA3BDB3), leafLine = Color(0x4DFFFFFF),
)

/** Inside a card: below the colour of a saved day and in the hollow end of the chart, and behind the tabs of the chart. */
val CardWell = Color(0xFF1F4238)
val CardGroove = Color(0x2E000000)

/** The second light of every page that is not green. */
val SecondGlow = Color(0xFF1F7A60)

/** The small pictures of the themes on the theme panel. */
val MiniCard = listOf(Color(0xFF3F9A7B), Color(0xFF1B5040))
val MiniDarkBox = Color(0xFF1D4639)

val LocalPalette = staticCompositionLocalOf { DarkPage }

val palette: Palette @Composable get() = LocalPalette.current
