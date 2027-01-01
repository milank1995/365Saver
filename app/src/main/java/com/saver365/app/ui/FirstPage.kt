package com.saver365.app.ui

import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saver365.app.R
import com.saver365.app.growth.Tap
import com.saver365.app.logic.BASE_MAX
import com.saver365.app.logic.Challenge
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.sin

// The picture is drawn for this size and then made as big as the page allows.
private val PictureWidth = 412.dp
private val PictureHeight = 370.dp
private val SmallestPicture = 120.dp

/** On the page the picture is smaller than it could be, so that the texts have room. */
private const val PICTURE_PART = .8f

/** The cards come in once. After that only a coin falls again and again. */
private const val ENTRANCE_MS = 2500
private const val ENTRANCE_ENDS = .45f
private const val COIN_MS = 1100
private const val COIN_REST_MS = 1900L
/** The part of [COIN_MS] in which the coin falls. In the rest the piggy bank nods. */
private const val FALL = .6f

// Where the coin starts behind the gold card, and the slot of the piggy bank.
private val CoinSize = 54.dp
private val CoinTop = 96.dp
private val Slot = 213.dp

/** One idea only: every day a new amount, save that much. The picture takes the room that the texts leave. */
@Composable
fun FirstPage(vm: AppViewModel, state: UiState, phoneCountry: String) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val page = constraints.maxHeight
    // On a short phone the texts stay close together.
    val air = if (isTight()) 0.dp else 12.dp * ((maxHeight - 460.dp) / 180.dp).coerceIn(0f, 1f)
    val money = state.money
    val total = money.units(remember { Challenge.figures((1..BASE_MAX).toList(), BASE_MAX, 1).total })
    val headline = stringResource(R.string.first_headline)
    val inYear = stringResource(R.string.in_one_year)
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Layout(
            content = {
                SavingPicture(vm, state.country.symbol, money.units(28), money.units(142), money.units(315), Modifier.clearAndSetSemantics { contentDescription = "$headline. $inYear: $total" })
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // In one line, so that nothing moves when the language changes.
                    if (isTight()) Text(headline, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    else FitText(headline, 28, colors.onSurface, FontWeight.Bold)
                    Text(inYear, Modifier.padding(top = 8.dp + air), color = colors.onSurfaceVariant, fontSize = 16.sp, lineHeight = 22.sp)
                    FittedNumber(total, total, 60, 1.2f, color = palette.goldText)
                    Row(Modifier.padding(top = 6.dp + air / 2, bottom = 16.dp + air / 2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppIcon(R.drawable.ic_lock, size = 18, tint = colors.onSurfaceVariant)
                        Text(stringResource(R.string.you_keep_it), Modifier.weight(1f, fill = false), color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                    LanguageTiles(phoneCountry, vm::setLanguage)
                }
            },
        ) { parts, constraints ->
            val edge = 8.dp.roundToPx()
            val loose = Constraints(maxWidth = constraints.maxWidth)
            val texts = parts[1].measure(loose)
            val free = page - texts.height - edge * 3
            val most = (PictureHeight * PICTURE_PART * (constraints.maxWidth / PictureWidth.toPx()).coerceAtMost(1.15f)).roundToPx()
            val picture = parts[0].measure(loose.copy(maxHeight = free.coerceIn(SmallestPicture.roundToPx(), maxOf(most, SmallestPicture.roundToPx()))))
            val used = picture.height + texts.height + edge * 3
            val height = maxOf(page, used)
            // On a tall phone the rest is shared above, between and below.
            val gap = edge + (height - used) / 4
            layout(constraints.maxWidth, height) {
                picture.place((constraints.maxWidth - picture.width) / 2, gap)
                texts.place(0, gap + picture.height + gap)
            }
        }
    }
}

/** The country on the first page. A tap opens the list. */
@Composable
fun CountryButton(state: UiState, onClick: () -> Unit) = Box(
    Modifier.clip(CircleShape).tappable(Tap.COUNTRY, onClick = onClick).heightIn(min = 48.dp), contentAlignment = Alignment.Center,
) {
    Box(Modifier.widthIn(max = 200.dp).flatBox(CircleShape, colors.surfaceVariant).heightIn(min = 40.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        FitText("${state.country.symbol} ${state.country.displayName(appLocale())}", 15, colors.onSurface, FontWeight.SemiBold, maxScale = 1.5f)
    }
}

/** Plays once, when the first picture of the app is gone. */
@Composable
private fun rememberEntrance(vm: AppViewModel): State<Float> {
    val motion = LocalMotion.current
    val time = remember { Animatable(if (motion && !vm.firstPlayed) 0f else 1f) }
    LaunchedEffect(motion) {
        if (!motion) time.snapTo(1f)
        if (time.value >= 1f) { vm.firstPlayed = true; return@LaunchedEffect }
        snapshotFlow { vm.splashGone }.first { it }
        vm.firstPlayed = true
        time.animateTo(ENTRANCE_ENDS, tween(((ENTRANCE_ENDS - time.value) * ENTRANCE_MS).toInt(), easing = LinearEasing))
        time.snapTo(1f)
    }
    return time.asState()
}

/**
 * From 0 to 1 for every coin, after the [entrance]. Between two coins and while the app is in the background nothing runs at all.
 * Read it only while drawing, so that no text is made again.
 */
@Composable
private fun rememberCoin(entrance: State<Float>): State<Float> {
    val motion = LocalMotion.current
    val coin = remember { Animatable(0f) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(motion, owner) {
        coin.snapTo(0f)
        if (!motion) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            coin.snapTo(0f)
            snapshotFlow { entrance.value >= 1f }.first { it }
            delay(300)
            while (true) {
                coin.animateTo(1f, tween(COIN_MS, easing = LinearEasing))
                coin.snapTo(0f)
                delay(COIN_REST_MS)
            }
        }
    }
    return coin.asState()
}

/** How far the part of the animation between [from] and [to] is, slower at its end. */
private fun State<Float>.part(from: Float, to: Float): Float {
    val at = ((value - from) / (to - from)).coerceIn(0f, 1f)
    return 1 - (1 - at) * (1 - at)
}

/** Three amounts come in and the one of today turns gold. Then coins fall from it into the piggy bank. */
@Composable
private fun SavingPicture(vm: AppViewModel, symbol: String, left: String, today: String, right: String, modifier: Modifier) {
    val time = rememberEntrance(vm)
    val coin = rememberCoin(time)
    BoxWithConstraints(modifier) {
        val real = LocalDensity.current
        val scale = minOf(maxWidth / PictureWidth, maxHeight / PictureHeight)
        Box(Modifier.size(PictureWidth * scale, PictureHeight * scale), contentAlignment = Alignment.Center) {
            // Everything in it grows with the picture, also the amounts. They ignore the font size of the phone.
            CompositionLocalProvider(LocalDensity provides Density(real.density * scale, 1f)) {
                Box(Modifier.requiredSize(PictureWidth, PictureHeight)) {
                    SideCard(time, left, 9.dp, -1)
                    SideCard(time, right, PictureWidth - 133.dp, 1)
                    Image(
                        painterResource(R.drawable.piggy), null,
                        Modifier.offset(72.dp, 132.dp).size(268.dp, 237.dp).graphicsLayer {
                            alpha = time.part(0f, .2f)
                            transformOrigin = TransformOrigin(.5f, .93f)
                            val nod = ((coin.value - FALL) / (1 - FALL)).coerceIn(0f, 1f)
                            val bend = sin(nod * PI.toFloat())
                            rotationZ = 2.5f * bend
                            scaleY = 1f - .03f * bend
                        },
                    )
                    FallingCoin(coin, symbol)
                    TodayCard(time, today)
                }
            }
        }
    }
}

@Composable
private fun SideCard(time: State<Float>, amount: String, left: Dp, side: Int) = Box(
    Modifier.offset(left, 36.dp).size(124.dp, 98.dp).graphicsLayer {
        val come = time.part(if (side < 0) 0f else .08f, if (side < 0) .2f else .28f)
        alpha = come
        rotationZ = 13f * side
        translationX = (1 - come) * 60.dp.toPx() * side
    }.background(palette.sideCard, RoundedCornerShape(24.dp)).padding(start = if (side > 0) 30.dp else 12.dp, end = if (side > 0) 12.dp else 30.dp),
    contentAlignment = Alignment.Center,
) { FittedNumber(amount, amount, 32, 1f, color = palette.onSideCard) }

/** It comes from behind the gold card and ends at the slot. What is below the slot is cut off, so it never lies in front of the piggy bank. */
@Composable
private fun FallingCoin(coin: State<Float>, symbol: String) {
    val motion = LocalMotion.current
    Box(Modifier.offset(201.dp - CoinSize / 2, 0.dp).size(CoinSize, Slot).clipToBounds()) {
        Box(
            Modifier.size(CoinSize).graphicsLayer {
                val fall = (coin.value / FALL).coerceIn(0f, 1f)
                // Without motion it stands half in the slot.
                val center = if (motion) CoinTop + (Slot + CoinSize / 2 - CoinTop) * (fall * fall) else Slot - 3.dp
                translationY = (center - CoinSize / 2).toPx()
                alpha = if (motion && coin.value == 0f) 0f else 1f
            }.drawBehind {
                drawCircle(Brush.linearGradient(listOf(Color(0xFFFFD98A), Color(0xFFF2A93B))))
                drawCircle(Color(0xFFFFEBC0), size.minDimension * .4f, style = Stroke(2.dp.toPx()))
            }.padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center,
        ) { FittedNumber(symbol, symbol, 28, 1f, color = Color(0xFF96580A)) }
    }
}

@Composable
private fun TodayCard(time: State<Float>, amount: String) {
    val plain = palette.sideCard
    val gold = palette.gold
    val golden by remember(time) { derivedStateOf { time.value >= .35f } }
    val color = if (golden) palette.onGold else palette.onSideCard
    Column(
        Modifier.offset((PictureWidth - 180.dp) / 2, 12.dp).size(180.dp, 119.dp).graphicsLayer {
            val come = time.part(.04f, .24f)
            alpha = come
            val grow = .9f + .1f * time.part(.28f, .42f)
            scaleX = grow
            scaleY = grow
            translationY = (come - 1) * 40.dp.toPx()
            shadowElevation = 10.dp.toPx() * come
            shape = RoundedCornerShape(24.dp)
            clip = true
        }.drawBehind { drawRect(lerp(plain, gold, time.part(.28f, .42f))) }.padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        FitText(stringResource(R.string.today), 17, color, FontWeight.SemiBold)
        FittedNumber(amount, amount, 54, 1f, color = color)
    }
}
