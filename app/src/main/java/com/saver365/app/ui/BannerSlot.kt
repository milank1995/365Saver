package com.saver365.app.ui

import android.view.ViewGroup
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.saver365.app.R
import com.saver365.app.ads.Banner
import com.saver365.app.ads.BannerState
import com.saver365.app.ads.Cap
import com.saver365.app.growth.AdsConfig
import com.saver365.app.growth.BannerPlace
import kotlinx.coroutines.flow.first
import kotlin.random.Random

/** A thin line and empty space between the menu and the ad, so that nobody hits the ad by mistake. */
private val LINE = 1.dp
private val GAP = 12.dp

/** The main pages, each with its own entry in Remote Config. All other pages never have a banner. */
fun bannerEntry(ads: AdsConfig, screen: Screen): BannerPlace? = when (screen) {
    Screen.TODAY -> ads.today
    Screen.CALENDAR -> ads.calendar
    Screen.PROGRESS -> ads.progress
    Screen.GOAL -> ads.goal
    Screen.SETTINGS -> ads.settings
    else -> null
}

fun bannerPlace(vm: AppViewModel, screen: Screen): BannerPlace? = bannerEntry(vm.growth.values.ads, screen)?.let(vm.ads::place)

/** The banners of this session by unit id, empty when it has none. They live above the pages, and pages with the same unit id share one. */
@Composable
fun rememberBanners(vm: AppViewModel): Map<String, Banner> {
    if (vm.ads.hasSlot != true) return emptyMap()
    val units = remember { Screen.entries.mapNotNull { bannerPlace(vm, it)?.unitId }.distinct() }
    return units.mapNotNull { unit -> key(unit) { rememberBanner(vm, unit) }?.let { unit to it } }.toMap()
}

@Composable
private fun rememberBanner(vm: AppViewModel, unitId: String): Banner? {
    val activity = LocalContext.current.findActivity() ?: return null
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }.value.toInt()
    val banner = remember(activity, width) { Banner(activity, vm.ads, unitId, width) }
    val life = LocalLifecycleOwner.current.lifecycle
    val capped = vm.ads.cap != Cap.NONE
    if (capped) LaunchedEffect(banner) { banner.stop() }
    else if (banner.wanted) LaunchedEffect(banner) { banner.run { life.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) } } }
    LifecycleResumeEffect(banner) {
        banner.resume()
        onPauseOrDispose { banner.pause() }
    }
    DisposableEffect(banner) { onDispose { banner.close() } }
    return banner
}

/** The height that a page has to give up, without the gesture area below. */
@Composable
fun slotHeight(banner: Banner): Dp = with(LocalDensity.current) { banner.heightPx.toDp() } + LINE + GAP

/** The place of the banner at the very bottom. It keeps its size, whatever is in it. While it is not [shown] it takes no space, but the ad stays loaded. */
@Composable
fun BannerSlot(banner: Banner, shimmer: Boolean, covered: Boolean, modifier: Modifier, shown: () -> Boolean) {
    val height = with(LocalDensity.current) { banner.heightPx.toDp() }
    val view = banner.view
    val hidden = covered || !shown()
    SideEffect { banner.hide(hidden) }
    Column(
        modifier.layout { measurable, constraints ->
            val content = measurable.measure(constraints)
            if (shown()) layout(content.width, content.height) { content.place(0, 0) } else layout(0, 0) {}
        }.fillMaxWidth().background(colors.background).navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = LINE, color = colors.outlineVariant)
        Spacer(Modifier.height(GAP))
        Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
            val here by animateFloatAsState(if (banner.state == BannerState.SHOWN) 1f else 0f, if (LocalMotion.current) tween(150) else snap(), label = "ad")
            if (here < 1f) {
                if (banner.state == BannerState.TIP) Tip() else Shimmer(moving = shimmer && !hidden && banner.state == BannerState.LOADING)
            }
            if (view != null) {
                AndroidView({ (view.parent as? ViewGroup)?.removeView(view); view }, Modifier.graphicsLayer { alpha = here })
            }
        }
    }
}

/** A soft light that moves over a plain box while the ad is loading. Nothing in it looks like an ad. */
@Composable
private fun Shimmer(moving: Boolean) {
    val at: State<Float> = if (moving && LocalMotion.current) {
        rememberInfiniteTransition(label = "shimmer").animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "light")
    } else remember { mutableFloatStateOf(0f) }
    val box = palette.box
    val light = palette.track
    Box(
        Modifier.fillMaxSize().clearAndSetSemantics {}.background(box).drawBehind {
            val band = size.width * .45f
            val left = -band + (size.width + band) * at.value
            drawRect(Brush.horizontalGradient(listOf(light.copy(alpha = 0f), light.copy(alpha = light.alpha * .8f), light.copy(alpha = 0f)), left, left + band), Offset(left, 0f), size.copy(width = band))
        },
    )
}

/** Without an ad there is one quiet line about saving. The text grows with the phone's font only as far as the place allows. */
@Composable
private fun Tip() {
    val tips = LocalTexts.current.getStringArray(R.array.saving_tips)
    val which = remember { Random.nextInt(tips.size) }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f))) {
        Muted(tips[which], Modifier.fillMaxWidth().padding(horizontal = 16.dp), TextAlign.Center)
    }
}
