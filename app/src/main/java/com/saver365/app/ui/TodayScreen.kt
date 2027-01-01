package com.saver365.app.ui

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Stats
import java.time.LocalDate

/** Where the page of today stands. The card has the same size and place in all of them. */
private enum class Step { WAITING, CLOSED, OPENED, SAVED, OVER }

private fun stepOf(stats: Stats): Step {
    val day = stats.challenge.days.getOrNull(stats.today)
    return when {
        stats.today < 0 -> Step.WAITING
        day == null -> Step.OVER
        day.saved -> Step.SAVED
        day.opened -> Step.OPENED
        else -> Step.CLOSED
    }
}

/** The page takes the colour of the month that was opened, and is green until then. */
fun todayAccent(stats: Stats): Accent = when (stepOf(stats)) {
    Step.OPENED, Step.SAVED -> accentOf(dayOf(stats).month)
    else -> Accent.GREEN
}

private fun dayOf(stats: Stats): LocalDate = Engine.dateOf(stats.challenge.days[stats.today].number, stats.challenge.length)

/**
 * All heights of the page. They are fixed for a phone and its font, whatever the day looks like, so nothing can jump.
 * Only the card grows into the room that is left. [level] is 0 for a tall phone and 3 for the shortest one, see [levelOf].
 *
 * An ad below the page or a large font takes room away. Then first the gaps between the blocks get smaller ([outer] up to 1), after that the gaps
 * in the card ([inner] up to 1). Texts and buttons keep their size.
 */
private class Room(private val level: Int, private val font: Float, private val outer: Float = 0f, private val inner: Float = 0f) {
    private fun pick(vararg sizes: Int): Int = sizes[level]
    private fun line(size: Int): Dp = (size * font).dp
    private fun gap(normal: Int, least: Int, part: Float): Dp = (normal - (normal - least).coerceAtLeast(0) * part).dp

    val padTop = gap(pick(24, 18, 14, 12), 14, inner)
    val padBottom = gap(pick(20, 20, 16, 14), 16, inner)
    val head = maxOf(36.dp, line(22) + 8.dp)
    val numberTop = gap(pick(16, 6, 4, 0), 4, inner)
    val numberSize = pick(76, 58, 48, 42)
    val longNumberSize = pick(56, 46, 38, 36)
    val number = (pick(84, 66, 54, 48) * font.coerceAtMost(NUMBER_SCALE)).dp
    val sub = line(22)
    val barTop = gap(pick(26, 14, 12, 9), 12, inner)
    val barBottom = gap(pick(10, 8, 4, 4), 4, inner)
    val ends = line(18)
    val slot = maxOf(pick(52, 52, 48, 44).dp, line(22) + 20.dp)
    val pillTop = gap(pick(12, 12, 8, 8), 8, inner)
    val pill = maxOf(pick(52, 52, 46, 44).dp, line(22) + 20.dp)
    val card = padTop + padBottom + head + numberTop + number + sub + barTop + 6.dp + barBottom + ends + 6.dp + slot + pillTop + pill

    /** A taller card would only have an empty hole in it. What is left over goes below the week. */
    val tallestCard = maxOf(408.dp, card)

    /** Short phones leave out "First week: 1 / 7". */
    val captions = level < 2
    val caption = line(18)
    val captionTop = gap(pick(36, 26, 0, 0), BELOW_CARD, outer)
    fun weekTop(captioned: Boolean) = if (captioned) pick(12, 8, 0, 0).dp else gap(pick(44, 36, 28, 24), BELOW_CARD, outer)
    val circle = pick(40, 36, 32, 32).dp
    val circleGap = pick(8, 6, 3, 2).dp
    val dayName = line(18)
    val rowTop = gap(pick(20, 20, 8, 6), 12, outer)
    val row = maxOf(pick(62, 62, 54, 50).dp, line(if (font > 1.3f) 62 else 48))

    fun below(captioned: Boolean): Dp =
        (if (captioned) caption + captionTop else 0.dp) + weekTop(captioned) + circle + circleGap + dayName + rowTop + row
}

private fun levelOf(height: Dp): Int = if (height >= 770.dp) 0 else if (height >= 700.dp) 1 else if (height > 640.dp) 2 else LOWEST_LEVEL

private const val LOWEST_LEVEL = 3
private const val NUMBER_SCALE = 1.2f
private const val TOP = 8
private const val BOTTOM = 12

/** The two leaves below the card are 17 high, and 12 stay free. */
private const val BELOW_CARD = 29

/** With an ad the card never gets lower than this. */
private val LOWEST_CARD = 294.dp

/** How the page is divided. [card] is null when the page has to scroll. */
private class Division(val room: Room, val card: Dp?, val banner: Boolean)

/** [space] is what the page has without an ad, [slot] what an ad would take of it. It is the same for a closed, an open and a saved day. */
private fun divide(height: Dp, font: Float, space: Dp, slot: Dp, firstWeek: Boolean): Division {
    val level = levelOf(height)
    val room = Room(level, font)
    fun rest(r: Room, space: Dp) = space - TOP.dp - BOTTOM.dp - r.below(firstWeek && r.captions)

    /** The gaps give way, first the outer ones. Null when that is not enough. */
    fun squeezed(level: Int, card: Dp, left: Dp, lowest: Dp, banner: Boolean): Division? {
        val room = Room(level, font)
        val saved = rest(Room(level, font, outer = 1f), left) - rest(room, left)
        val outer = if (saved > 0.dp) ((card - rest(room, left)) / saved).coerceIn(0f, 1f) else 0f
        val lower = min(card, rest(Room(level, font, outer), left))
        val smallest = Room(level, font, outer, 1f).card
        if (lower < maxOf(lowest, smallest)) return null
        val inner = if (lower >= room.card) 0f else ((room.card - lower) / (room.card - smallest)).coerceIn(0f, 1f)
        return Division(Room(level, font, outer, inner), lower, banner)
    }

    val free = rest(room, space)
    val card = min(maxOf(free, room.card), room.tallestCard)
    // With an ad the page may look like that of a shorter phone. Three buttons at the bottom alone take 48 dp.
    if (slot > 0.dp) for (each in level..LOWEST_LEVEL) squeezed(each, card, space - slot, LOWEST_CARD, banner = true)?.let { return it }
    // A very small phone or a large font: the page wins, not the ad.
    if (free >= room.card) return Division(room, card, banner = false)
    return squeezed(level, room.card, space, 0.dp, banner = false) ?: Division(room, null, banner = false)
}

/** If the page of today can give up the room for an ad without scrolling. */
fun todayHasRoom(stats: Stats, height: Dp, font: Float, space: Dp, slot: Dp): Boolean = divide(height, font, space, slot, stats.today < 7).banner

/**
 * [height] is what the phone has between its button bar and its top edge, without what a taller status bar takes.
 * [slot] is what an ad would take, see [todayHasRoom].
 */
@Composable
fun TodayScreen(vm: AppViewModel, state: UiState, stats: Stats, height: Dp, slot: Dp) {
    val step = stepOf(stats)
    val font = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val parts = divide(height, font, maxHeight, slot, stats.today < 7)
        val room = parts.room
        val firstWeek = stats.today < 7 && room.captions
        // Scrolls only when a very large font leaves no other way.
        val fits = parts.card != null
        Column(
            Modifier.fillMaxWidth().height(if (parts.banner) maxHeight - slot else maxHeight).then(if (fits) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(start = 16.dp, end = 16.dp, top = TOP.dp, bottom = BOTTOM.dp),
        ) {
            Hero(vm, state, stats, step, room, Modifier.height(parts.card ?: room.card))
            if (firstWeek) {
                val done = stats.savedIndices.count { it < 7 }
                FitText(
                    stringResource(R.string.first_week, done.toString()), 13, colors.onSurfaceVariant, FontWeight.Normal,
                    Modifier.fillMaxWidth().padding(top = room.captionTop).height(room.caption), TextAlign.Center,
                )
            }
            Week(vm, stats, room, Modifier.padding(top = room.weekTop(firstWeek)))
            if (fits) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(room.rowTop))
            Box(Modifier.fillMaxWidth().height(room.row)) {
                when {
                    step == Step.OPENED -> Unit
                    step == Step.SAVED || step == Step.WAITING -> GoalRow(vm, state, stats)
                    stats.pending.isNotEmpty() -> PendingRow(vm, state, stats)
                    step == Step.OVER -> GoalRow(vm, state, stats)
                }
            }
        }
    }
}

// The card

@Composable
private fun Hero(vm: AppViewModel, state: UiState, stats: Stats, step: Step, room: Room, modifier: Modifier) {
    val c = stats.challenge
    val padding = PaddingValues(start = 20.dp, end = 20.dp, top = room.padTop, bottom = room.padBottom)
    // One card for all states: only what is inside changes.
    GlassCard(modifier, leaves = true, button = Tap.OPEN_DAY.takeIf { step == Step.CLOSED }, onClick = vm::openToday, padding = padding) {
        when (step) {
            Step.WAITING -> Waiting(vm, state, stats, room)
            Step.CLOSED -> Closed(state, stats, room)
            Step.OPENED -> Opened(vm, state, stats, room)
            Step.SAVED -> Saved(vm, state, stats, room)
            Step.OVER -> Total(state, stats, room, just = false, label = {
                HeadLabel(R.drawable.ic_trophy, stringResource(R.string.challenge_over), Accent.GREEN)
            }, sub = countResource(R.plurals.challenge_over_text, c.length, c.length.toString(), stats.savedIndices.size.toString())) {
                Pill(stringResource(R.string.new_challenge), R.drawable.ic_restart, room, button = Tap.NEW_CHALLENGE, onClick = vm::prepareNewChallenge)
            }
        }
    }
}

@Composable
private fun ColumnScope.Waiting(vm: AppViewModel, state: UiState, stats: Stats, room: Room) {
    val c = stats.challenge
    Head(room) { HeadLabel(R.drawable.ic_starting_soon, stringResource(R.string.starting_soon), Accent.ORANGE) }
    val left = -stats.today
    if (left == 1) stringResource(R.string.tomorrow).let { BigNumber(it, room, long = it.length > 5) }
    else BigNumber(countResource(R.plurals.days_count, left), room)
    Sub(stringResource(R.string.first_day_on, c.start.long(appLocale())), room)
    val sweep = rememberSweep()
    DotLine(Accent.ORANGE, room) { sweep.value }
    Range(state, c, 0, room)
    Spacer(Modifier.weight(1f))
    // When the date of the phone was set back there may already be savings; they must not be replaced.
    if (vm.canStartToday(c)) Pill(stringResource(R.string.start_today), R.drawable.ic_tap, room, button = Tap.START_TODAY, onClick = vm::startToday)
}

@Composable
private fun ColumnScope.Closed(state: UiState, stats: Stats, room: Room) {
    val label = if (stats.savedIndices.isEmpty()) stringResource(R.string.first_day)
    else stringResource(R.string.day_of_challenge, (stats.today + 1).toString(), stats.challenge.length.toString())
    Head(room) { HeadLabel(R.drawable.ic_calendar, label, Accent.ORANGE) }
    BigNumber(state.country.symbol + " ?", room)
    Sub(stringResource(R.string.how_much_today), room)
    val sweep = rememberSweep()
    DotLine(Accent.ORANGE, room) { sweep.value }
    Range(state, stats.challenge, stats.today, room)
    Spacer(Modifier.weight(1f))
    // The whole card is the button, so this one only shows where to tap.
    Pill(stringResource(R.string.tap_to_open), R.drawable.ic_tap, room)
}

@Composable
private fun ColumnScope.Opened(vm: AppViewModel, state: UiState, stats: Stats, room: Room) {
    val c = stats.challenge
    val i = stats.today
    val day = c.days[i]
    val date = Engine.dateOf(day.number, c.length)
    val accent = accentOf(date.month)
    val amount = c.amountAt(i)
    val just = justNow(vm, Moment.DAY_OPENED)
    Head(room) {
        HeadLabel(R.drawable.ic_calendar, "${date.dayOfMonth} ${date.monthName(appLocale())}", accent)
        val left = vm.swapsLeft(state.settings)
        val smaller = c.smallerDays(i).isNotEmpty()
        val offer = left == 0 && smaller && vm.mayOfferVideo()
        if (offer) LaunchedEffect(Unit) { vm.prepareVideo() }
        if (offer && vm.video.ready) CornerButton(Tap.SMALLER_VIDEO, stringResource(R.string.smaller_video), R.drawable.ic_play) { vm.panel = Panel.VideoOffer }
        else CornerButton(Tap.SMALLER, stringResource(R.string.smaller) + " ($left)", R.drawable.ic_down, left > 0 && smaller, vm::swapToday)
    }
    val turn = rememberOnce(just, tween(420, easing = EaseOut))
    BigNumber(
        state.money.text(amount), room,
        Modifier.graphicsLayer {
            rotationX = 80f * (1f - turn.value)
            alpha = turn.value
            cameraDistance = 14f
        },
    )
    Sub(stringResource(R.string.day_of_year, day.number.toString()), room)
    val (low, high) = range(c, i)
    val place = rememberSettle(if (high > low) .03f + .94f * ((amount - low).toFloat() / (high - low)).coerceIn(0f, 1f) else .5f, just)
    DotLine(accent, room) { place.value }
    Range(state, c, i, room)
    Spacer(Modifier.weight(1f))
    val shown = rememberOnce(just, tween(350, easing = EaseOut))
    Places(vm, state, accent, Modifier.fillMaxWidth().height(room.slot).graphicsLayer { alpha = shown.value })
    Pill(stringResource(R.string.confirm_saved, state.money.text(amount)), R.drawable.ic_check, room, button = Tap.SAVE) { vm.saveDay(i) }
}

@Composable
private fun ColumnScope.Saved(vm: AppViewModel, state: UiState, stats: Stats, room: Room) {
    val i = stats.today
    val place = stats.challenge.days[i].place ?: return
    val just = justNow(vm, Moment.DAY_SAVED)
    Total(state, stats, room, just, label = {
        val grow = rememberOnce(just, tween(400, easing = EaseOut))
        val amount = state.money.text(stats.challenge.amountAt(i))
        HeadLabel(
            R.drawable.ic_check_circle, stringResource(R.string.amount_in_place, amount, placeName(place)), Accent.GREEN,
            Modifier.graphicsLayer { scaleX = .4f + .6f * grow.value; scaleY = scaleX; alpha = grow.value },
        )
        CornerButton(Tap.UNDO, stringResource(R.string.undo), R.drawable.ic_undo, true) { vm.removeDay(i) }
    }, sub = stringResource(R.string.total_saved)) {
        if (i == stats.challenge.length - 1) Pill(stringResource(R.string.new_challenge), R.drawable.ic_restart, room, button = Tap.NEW_CHALLENGE, onClick = vm::prepareNewChallenge)
        else Pill(stringResource(R.string.next_day_in, vm.hoursLeft.toString()), R.drawable.ic_lock, room, quiet = true)
    }
}

/** The total with its bar. When the day was saved [just] now, both grow from what was there before. */
@Composable
private fun ColumnScope.Total(
    state: UiState, stats: Stats, room: Room, just: Boolean, label: @Composable RowScope.() -> Unit, sub: String, button: @Composable () -> Unit,
) {
    Head(room, label)
    val amount = stats.challenge.days.getOrNull(stats.today)?.let { stats.challenge.amountAt(stats.today) } ?: 0L
    val before = if (just) maxOf(0L, stats.saved - amount) else stats.saved
    val total by rememberRunning(before, stats.saved, state.country.unitMinor)
    BigNumber(state.money.headline(total), room, widest = state.money.headline(stats.saved))
    Sub(sub, room)
    val from = if (stats.total == 0L) 0f else before.toFloat() / stats.total
    val part = rememberOnce(just, tween(800, easing = EaseOut))
    val green = Accent.GREEN.color
    val track = colors.outlineVariant
    Canvas(Modifier.fillMaxWidth().padding(top = room.barTop, bottom = room.barBottom).height(6.dp)) {
        drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
        val full = (from + (stats.progress - from) * part.value).coerceIn(0f, 1f) * size.width
        drawRoundRect(green, size = Size(maxOf(size.height, full), size.height), cornerRadius = CornerRadius(size.height / 2))
    }
    Ends(percentText(stats.progress), state.money.text(stats.total), room)
    Spacer(Modifier.weight(1f))
    button()
}

// Parts of the card

@Composable
private fun Head(room: Room, content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().height(room.head), verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp), content = content,
)

@Composable
private fun BigNumber(text: String, room: Room, modifier: Modifier = Modifier, widest: String = text, long: Boolean = widest.length > 8) = FittedNumber(
    text, widest, if (long) room.longNumberSize else room.numberSize, NUMBER_SCALE,
    modifier.fillMaxWidth().padding(top = room.numberTop).height(room.number),
)

@Composable
private fun Sub(text: String, room: Room) = Box(Modifier.fillMaxWidth().height(room.sub), contentAlignment = Alignment.CenterStart) {
    FitText(text, 15, colors.onSurfaceVariant, FontWeight.Normal)
}

/** The line from the smallest to the biggest amount. [at] is read while drawing, so a moving dot redraws nothing else. */
@Composable
private fun DotLine(accent: Accent, room: Room, at: () -> Float) {
    val ring = accent.color.copy(alpha = .45f)
    val track = colors.outlineVariant
    val knob = colors.onSurface
    Canvas(Modifier.fillMaxWidth().padding(top = room.barTop, bottom = room.barBottom).height(6.dp)) {
        drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
        val center = Offset(size.width * at(), size.height / 2)
        drawCircle(ring, 13.dp.toPx(), center)
        drawCircle(knob, 8.dp.toPx(), center)
    }
}

/** The smallest and the biggest amount that a day can bring in the plan of day [i]. */
private fun range(c: Challenge, i: Int): Pair<Long, Long> {
    val plan = c.planAt(i)
    return Engine.amount(1, plan) * c.unitMinor to Engine.amount(if (c.length == 366) 366 else 365, plan) * c.unitMinor
}

@Composable
private fun Range(state: UiState, c: Challenge, i: Int, room: Room) {
    val (low, high) = range(c, i)
    Ends(state.money.text(low), state.money.text(high), room)
}

@Composable
private fun Ends(left: String, right: String, room: Room) = Row(Modifier.fillMaxWidth().height(room.ends), horizontalArrangement = Arrangement.SpaceBetween) {
    FitText(left, 13, colors.onSurfaceVariant, FontWeight.Normal)
    FitText(right, 13, colors.onSurfaceVariant, FontWeight.Normal)
}

/** The button at the bottom of the card. Without a [button] it only tells something. */
@Composable
private fun Pill(text: String, icon: Int, room: Room, quiet: Boolean = false, button: Tap? = null, onClick: () -> Unit = {}) {
    val color = if (quiet) colors.onSurface else palette.onButton
    val tap = if (button != null) Modifier.tappable(button, onClick = onClick) else Modifier
    Row(
        Modifier.fillMaxWidth().padding(top = room.pillTop).height(room.pill).clip(CircleShape)
            .background(if (quiet) colors.surfaceVariant else palette.button).then(tap).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        AppIcon(icon, size = 20, tint = color)
        FitText(text, 15, color, if (quiet) FontWeight.Medium else FontWeight.SemiBold, Modifier.weight(1f, fill = false))
    }
}

/** Like [PlacePicker], but always one row high, so that the card keeps its size. */
@Composable
private fun Places(vm: AppViewModel, state: UiState, accent: Accent, modifier: Modifier) {
    val tight = isTight()
    val onChosen = palette.onChosen ?: colors.onSurface
    Row(modifier.background(colors.surfaceVariant, CircleShape).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        placesFor(state.country).forEach { place ->
            val on = place == state.settings.place
            Row(
                Modifier.weight(1f).fillMaxSize().clip(CircleShape).background(if (on) palette.chosen else Color.Transparent)
                    .choosable(Tap.PLACE, on) { vm.setPlace(place) }.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                if (!tight) AppIcon(placeIcon(place), size = 18, tint = if (on) onChosen else accent.color)
                FitText(placeName(place), 15, if (on) onChosen else colors.onSurface, if (on) FontWeight.SemiBold else FontWeight.Medium, Modifier.weight(1f, fill = false))
            }
        }
    }
}

// Below the card

/** The first seven days of the challenge, later the last seven. */
@Composable
private fun Week(vm: AppViewModel, stats: Stats, room: Room, modifier: Modifier) {
    val c = stats.challenge
    val names = LocalTexts.current.getStringArray(R.array.weekdays)
    val locale = appLocale()
    val last = stats.today.coerceIn(0, c.length - 1)
    val first = if (last < 7) 0 else last - 6
    val spokenTitle = stringResource(R.string.last_7_days)
    Row(modifier.fillMaxWidth().semantics { contentDescription = spokenTitle }) {
        for (n in first until first + 7) {
            val day = c.days.getOrNull(n)
            if (day == null) {
                Spacer(Modifier.weight(1f))
                continue
            }
            val date = c.dateAt(n)
            // Before the start the first day is the next one to come.
            val now = n == stats.today || (stats.today < 0 && n == 0)
            val late = n < stats.today && !day.saved
            val known = n < stats.today || day.saved || (n == stats.today && day.opened)
            val status = stringResource(if (day.saved) R.string.status_saved else R.string.status_pending)
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .then(if (known) Modifier.tappable(Tap.WEEK_DAY, role = null) { vm.panel = Panel.DayInfo(n) } else Modifier)
                    .clearAndSetSemantics {
                        contentDescription = date.long(locale) + if (known) ", $status" else ""
                        if (known) role = Role.Button
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val ring = when {
                    // On a pale page a white ring would be lost, so today has a gap in its own colour.
                    now && day.saved && palette.light -> Modifier.innerRing(colors.background)
                    now -> Modifier.border(2.dp, colors.onSurface, CircleShape)
                    late -> Modifier.dashedRing(Accent.ORANGE.color)
                    else -> Modifier
                }
                val back = if (day.saved) Accent.GREEN.color else if (now || late) Color.Transparent else palette.later
                Box(Modifier.size(room.circle).background(back, CircleShape).then(ring), contentAlignment = Alignment.Center) {
                    if (day.saved) AppIcon(R.drawable.ic_check, size = 20, tint = colors.onPrimary)
                    else FitText(
                        date.dayOfMonth.toString(), 13, if (now) colors.onSurface else if (late) Accent.ORANGE.color else palette.onLater,
                        if (now) FontWeight.SemiBold else FontWeight.Normal, maxScale = 1.3f,
                    )
                }
                Spacer(Modifier.height(room.circleGap))
                Box(Modifier.height(room.dayName), contentAlignment = Alignment.Center) {
                    FitText(
                        names[date.dayOfWeek.value - 1], 13, if (now) colors.onSurface else colors.onSurfaceVariant,
                        if (now) FontWeight.SemiBold else FontWeight.Normal, maxScale = 1.4f,
                    )
                }
            }
        }
    }
}

private fun Modifier.innerRing(color: Color): Modifier = drawBehind { drawCircle(color, size.minDimension / 2 - 3.dp.toPx(), style = Stroke(2.dp.toPx())) }

private fun Modifier.dashedRing(color: Color): Modifier = drawBehind {
    val line = 1.5.dp.toPx()
    val dash = 3.dp.toPx()
    drawCircle(color, size.minDimension / 2 - line / 2, style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
}

@Composable
private fun BottomRow(button: Tap, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxSize().flatBox(RoundedCornerShape(20.dp)).tappable(button, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    content = {
        content()
        AppIcon(R.drawable.ic_next, tint = colors.onSurfaceVariant)
    },
)

/** One line, or two when the font is so large that one line would become tiny. */
@Composable
private fun RowTitle(text: String) {
    if (isTight()) Text(text, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 3)
    else FitText(text, 15, colors.onSurface, FontWeight.SemiBold)
}

@Composable
private fun PendingRow(vm: AppViewModel, state: UiState, stats: Stats) = BottomRow(Tap.PENDING_ROW, { vm.openTab(Screen.CALENDAR) }) {
    IconTile(R.drawable.ic_schedule, Accent.ORANGE)
    val title = countResource(R.plurals.days_pending, stats.pending.size)
    val amount = state.money.text(stats.pendingAmount)
    if (isTight()) {
        Column(Modifier.weight(1f)) {
            RowTitle(title)
            FitText(amount, 15, colors.onSurface, FontWeight.SemiBold)
        }
    } else {
        Box(Modifier.weight(1f)) { RowTitle(title) }
        FitText(amount, 15, colors.onSurface, FontWeight.SemiBold)
    }
}

@Composable
private fun GoalRow(vm: AppViewModel, state: UiState, stats: Stats) = BottomRow(Tap.GOAL_ROW, { vm.openTab(Screen.GOAL) }) {
    val settings = state.settings
    val goal = settings.goalMinor
    val accent = accentOf(settings.goalKind)
    val part = if (goal > 0) (stats.saved.toDouble() / goal).toFloat().coerceIn(0f, 1f) else 0f
    val track = colors.outlineVariant
    val color = accent.color
    Box(
        Modifier.size(44.dp).drawBehind {
            val line = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            val inset = Offset(line.width / 2, line.width / 2)
            val area = Size(size.width - line.width, size.height - line.width)
            drawArc(track, 0f, 360f, false, inset, area, style = line)
            if (part > 0f) drawArc(color, -90f, 360f * part, false, inset, area, style = line)
        },
        contentAlignment = Alignment.Center,
    ) { AppIcon(if (goal > 0) goalIcon(settings.goalKind) else R.drawable.ic_flag, size = 20, tint = color) }
    Column(Modifier.weight(1f)) {
        if (goal <= 0) {
            RowTitle(stringResource(R.string.goal_ask))
        } else {
            RowTitle(goalName(settings) + ", " + goalPercent(state, stats) + "%")
            FitText(goalStep(state, stats), 13, colors.onSurfaceVariant, FontWeight.Normal)
        }
    }
}
