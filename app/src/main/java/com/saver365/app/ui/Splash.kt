package com.saver365.app.ui

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.saver365.app.R
import com.saver365.app.StartTimes
import com.saver365.app.ads.OpenedFrom
import com.saver365.app.growth.Event
import com.saver365.app.growth.Page
import com.saver365.app.growth.Tap
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.sin

private const val SPLASH_MS = 660
/** How long the coin waits for the page below to be drawn. Afterwards it falls without a stop. */
private const val DRAW_WITHIN_MS = 400L
/** Before Android 12: how long a quick start waits before it shows a picture at all. */
private const val STILL_MS = 500L
private const val FADE_MS = 200
private const val BREATH_MS = 2600f

/**
 * The first picture: the app icon, with the coin falling into it. From Android 12 on Android itself shows the same picture without the coin
 * (`splash_still.xml`), in the same place and size, so nothing jumps. The page is drawn below while the picture is still.
 * From the reminder, the widget or the memory of the phone, and without animations, the page comes at once.
 * It has no text for a screen reader: Android itself says the name of the app when the window opens.
 */
@Composable
fun SplashPage(vm: AppViewModel) = PageTheme {
    val motion = LocalMotion.current
    val whole = vm.from == OpenedFrom.ICON
    var part by remember { mutableFloatStateOf(0f) }
    var breath by remember { mutableFloatStateOf(0f) }
    var visible by remember { mutableStateOf(whole || Build.VERSION.SDK_INT >= 31) }
    val page = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        StartTimes.mark("first picture")
        vm.pictureShown()
        if (whole && motion) {
            withTimeoutOrNull(DRAW_WITHIN_MS) { snapshotFlow { vm.pageReady }.first { it } }
            // The frame in which the page is drawn takes longer than the others.
            repeat(2) { withFrameNanos { } }
            play { part = it }
        }
        vm.splashPlayed()
        if (!visible) { delay(STILL_MS); visible = true }
        if (!motion) return@LaunchedEffect
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { breath = (it - start) / BREATH_MS }
    }
    LaunchedEffect(vm.opened) {
        if (!vm.opened) return@LaunchedEffect
        // The page below is drawn first.
        withFrameNanos { }
        // It is made invisible first: taking it away alone did not draw the screen again while nothing on the page moved.
        if (motion && whole) page.animateTo(0f, tween(FADE_MS)) else page.snapTo(0f)
        withFrameNanos { }
        StartTimes.mark("page can be used")
        vm.splashGone = true
    }
    // While it fades out, the page below can already be tapped.
    val covers = if (vm.opened && !vm.blocked) Modifier else Modifier.pointerInput(Unit) {}
    Frame(Modifier.graphicsLayer { alpha = page.value }.then(covers), visible || vm.blocked, vm.blocked && !vm.opened, { if (vm.blocked && !(whole && motion)) 1f else part }, { breath }) {
        if (vm.blocked && !vm.opened) OfflineMessage(vm)
    }
}

/** While the app is in use. A window of its own, so that it also lies over an open panel, which keeps what was typed. */
@Composable
fun OfflineCover(vm: AppViewModel) {
    val activity = LocalActivity.current
    Dialog({ activity?.moveTaskToBack(true) }, DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarIcons(top = LocalDark.current, bottom = LocalDark.current)
        PageTheme { Frame(Modifier, true, true, { 1f }, { 0f }) { OfflineMessage(vm) } }
    }
}

/** The picture is in the middle of the screen, where Android shows it. For a message it moves up. When the message is too long for the screen, both scroll together. */
@Composable
private fun Frame(modifier: Modifier, visible: Boolean, message: Boolean, part: () -> Float, breath: () -> Float, below: @Composable () -> Unit) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(modifier.fillMaxSize().background(colors.background)) {
        val middle by animateFloatAsState(if (!message) .5f else if (isTight()) .07f else .35f, if (LocalMotion.current) tween(PAGE_MS) else snap(), label = "picture")
        val above = ((maxHeight - PICTURE) * middle - statusBar).coerceAtLeast(0.dp)
        Column(Modifier.fillMaxSize().systemBarsPadding().then(if (message) Modifier.verticalScroll(rememberScrollState()) else Modifier), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(above))
            if (visible) Picture(part, breath) else Spacer(Modifier.size(PICTURE))
            below()
        }
    }
}

@Composable
private fun OfflineMessage(vm: AppViewModel) {
    val taps: (Tap) -> Unit = remember(vm) { { vm.growth.send(Event.buttonTap(it, Page.OFFLINE)) } }
    val context = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    LaunchedEffect(checking) {
        if (!checking) return@LaunchedEffect
        vm.tryInternetAgain()
        delay(1000)
        checking = false
    }
    LaunchedEffect(Unit) { vm.growth.send(Event.screenView(Page.OFFLINE)) }
    CompositionLocalProvider(LocalTaps provides taps) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // With a very large font the button matters more.
            if (!isTight()) Box(Modifier.padding(bottom = 12.dp).size(56.dp).background(colors.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
                AppIcon(R.drawable.ic_wifi_off, size = 28, tint = colors.onSurfaceVariant)
            }
            Text(stringResource(R.string.offline_title), color = colors.onSurface, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(stringResource(R.string.offline_text), Modifier.padding(top = 4.dp, bottom = 20.dp), color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            PrimaryButton(Tap.TRY_AGAIN, stringResource(R.string.try_again), enabled = !checking) { checking = true }
            SecondaryButton(Tap.WIFI_SETTINGS, stringResource(R.string.wifi_settings), Modifier.padding(top = 10.dp).flatBox(CircleShape), color = colors.onSurface) { context.openWifiSettings() }
        }
    }
}

/** From 0 to 1. A phone that is busy starting the app drops frames; the animation then takes a little longer, but no part of it is left out. */
private suspend fun play(show: (Float) -> Unit) {
    var played = 0f
    var before = withFrameNanos { it }
    while (played < SPLASH_MS) {
        withFrameNanos { now ->
            played += ((now - before) / 1_000_000f).coerceAtMost(40f)
            before = now
        }
        show((played / SPLASH_MS).coerceAtMost(1f))
    }
}

private val PICTURE = 144.dp

/** From [from] to [to] of the animation, as 0 to 1. */
private fun span(part: Float, from: Float, to: Float) = ((part - from) / (to - from)).coerceIn(0f, 1f)
private fun hop(part: Float, from: Float, to: Float) = sin(span(part, from, to) * PI.toFloat())

/** The app icon in three layers. [part] and [breath] are read only while drawing. */
@Composable
private fun Picture(part: () -> Float, breath: () -> Float) {
    val ground = painterResource(R.drawable.ic_launcher_background)
    val coin = painterResource(R.drawable.splash_coin)
    val bank = painterResource(R.drawable.splash_bank)
    Box(
        Modifier.size(PICTURE).clearAndSetSemantics {}.graphicsLayer {
            val size = 1f + .02f * sin(breath() * 2 * PI.toFloat())
            scaleX = size
            scaleY = size
        }.drawWithCache {
            // An icon shows the inner 72 of its 108 units.
            val whole = Size(size.width * 1.5f, size.height * 1.5f)
            val edge = -size.width * .25f
            val tile = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.width * .25f))) }
            onDrawBehind {
                val now = part()
                clipPath(tile) { translate(edge, edge) { with(ground) { draw(whole) } } }
                val fall = span(now, 0f, .48f)
                val above = if (fall < 1f) 2f * (1f - fall * fall) else .07f * hop(now, .48f, .79f) + .02f * hop(now, .79f, 1f)
                if (fall > 0f) translate(edge, edge - size.height * above) { with(coin) { draw(whole) } }
                val squeeze = 1f - .05f * hop(now, .48f, .76f)
                scale(2f - squeeze, squeeze, Offset(size.width / 2, size.height * .83f)) { translate(edge, edge) { with(bank) { draw(whole) } } }
            }
        },
    )
}
