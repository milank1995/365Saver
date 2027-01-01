package com.saver365.app.ui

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

private const val PICTURE_MS = 2500

/** One idea only: every day a new amount, save that much. The picture takes the room that the texts leave. */
@Composable
fun FirstPage(vm: AppViewModel, state: UiState, phoneCountry: String) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val page = constraints.maxHeight
    val money = state.money
    val total = money.units(remember { Challenge.figures((1..BASE_MAX).toList(), BASE_MAX, 1).total })
    val headline = stringResource(R.string.first_headline)
    val inYear = stringResource(R.string.in_one_year)
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Layout(
            content = {
                SavingPicture(vm, money.units(28), money.units(142), money.units(315), Modifier.clearAndSetSemantics { contentDescription = "$headline. $inYear: $total" })
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // In one line, so that nothing moves when the language changes.
                    if (isTight()) Text(headline, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    else FitText(headline, 28, colors.onSurface, FontWeight.Bold)
                    Text(inYear, Modifier.padding(top = 8.dp), color = colors.onSurfaceVariant, fontSize = 16.sp, lineHeight = 22.sp)
                    FittedNumber(total, total, 54, 1.2f, color = palette.goldText)
                    Row(Modifier.padding(top = 6.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            val most = (PictureHeight * (constraints.maxWidth / PictureWidth.toPx()).coerceAtMost(1.15f)).roundToPx()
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
private fun rememberPictureTime(vm: AppViewModel): State<Float> {
    val motion = LocalMotion.current
    val time = remember { Animatable(if (motion && !vm.firstPlayed) 0f else 1f) }
    LaunchedEffect(motion) {
        if (!motion) time.snapTo(1f)
        if (time.value >= 1f) { vm.firstPlayed = true; return@LaunchedEffect }
        snapshotFlow { vm.splashGone }.first { it }
        vm.firstPlayed = true
        time.animateTo(1f, tween(((1f - time.value) * PICTURE_MS).toInt(), easing = LinearEasing))
    }
    return time.asState()
}

/** How far the part of the animation between [from] and [to] is, slower at its end. */
private fun State<Float>.part(from: Float, to: Float): Float {
    val at = ((value - from) / (to - from)).coerceIn(0f, 1f)
    return 1 - (1 - at) * (1 - at)
}

/** Three amounts come in, the one of today turns gold and a copy of it drops into the piggy bank. */
@Composable
private fun SavingPicture(vm: AppViewModel, left: String, today: String, right: String, modifier: Modifier) {
    val time = rememberPictureTime(vm)
    BoxWithConstraints(modifier) {
        val real = LocalDensity.current
        val scale = minOf(maxWidth / PictureWidth, maxHeight / PictureHeight)
        Box(Modifier.size(PictureWidth * scale, PictureHeight * scale), contentAlignment = Alignment.Center) {
            // Everything in it grows with the picture, also the amounts. They ignore the font size of the phone.
            CompositionLocalProvider(LocalDensity provides Density(real.density * scale, 1f)) {
                Box(Modifier.requiredSize(PictureWidth, PictureHeight)) {
                    SideCard(time, left, 9.dp, -1)
                    SideCard(time, right, PictureWidth - 133.dp, 1)
                    val down = Modifier.offset((PictureWidth - 28.dp) / 2, 144.dp)
                    AppIcon(R.drawable.ic_back, down.graphicsLayer { rotationZ = -90f; alpha = time.part(.4f, .5f) }, size = 28, tint = palette.goldText)
                    Image(
                        painterResource(R.drawable.piggy), null,
                        Modifier.offset(72.dp, 132.dp).size(268.dp, 237.dp).graphicsLayer {
                            alpha = time.part(0f, .2f)
                            transformOrigin = TransformOrigin(.5f, .93f)
                            val nod = ((time.value - .74f) / .2f).coerceIn(0f, 1f)
                            val bend = sin(nod * PI.toFloat())
                            rotationZ = 2.5f * bend
                            scaleY = 1f - .03f * bend
                        },
                    )
                    TodayCard(time, today, falling = true)
                    TodayCard(time, today, falling = false)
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

/** The [falling] one is the copy that drops into the slot. */
@Composable
private fun TodayCard(time: State<Float>, amount: String, falling: Boolean) {
    val plain = palette.sideCard
    val gold = palette.gold
    val text = palette.onGold
    val before = palette.onSideCard
    Column(
        Modifier.offset((PictureWidth - 180.dp) / 2, 12.dp).size(180.dp, 119.dp).graphicsLayer {
            if (falling) {
                val fall = ((time.value - .5f) / .24f).coerceIn(0f, 1f)
                alpha = if (fall <= 0f || fall >= 1f) 0f else if (fall > .8f) (1 - fall) * 5 else 1f
                translationY = fall * fall * 144.dp.toPx()
                translationX = -fall * 5.dp.toPx()
                scaleX = 1f - .72f * fall
                scaleY = 1f - .85f * fall
            } else {
                val come = time.part(.04f, .24f)
                alpha = come
                val grow = .9f + .1f * time.part(.28f, .42f)
                scaleX = grow
                scaleY = grow
                translationY = (come - 1) * 40.dp.toPx()
                shadowElevation = 10.dp.toPx() * come
            }
            shape = RoundedCornerShape(24.dp)
            clip = true
        }.drawBehind { drawRect(if (falling) gold else lerp(plain, gold, time.part(.28f, .42f))) }.padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        val color: Color = if (falling || time.value >= .35f) text else before
        FitText(stringResource(R.string.today), 17, color, FontWeight.SemiBold)
        FittedNumber(amount, amount, 54, 1f, color = color)
    }
}
