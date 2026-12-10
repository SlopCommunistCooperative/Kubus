@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.slopcommunistcooperative.meowmos.ui.util

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.DefaultNavTransitions
import androidx.navigation.compose.NavHost
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt

private const val TransformDuration = 320
private val TransformEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val ChromeEnterEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private const val ChromeFadeDurationMs = 200
private const val ChromeStaggerStepMs = 40
private const val ChromeMaxStaggerSlot = 2
private const val ChromeTotalRevealMs = ChromeFadeDurationMs + ChromeStaggerStepMs * ChromeMaxStaggerSlot
private val ContainerBounds = BoundsTransform { _, _ -> tween(TransformDuration, easing = TransformEasing) }
private val SnapContainerBounds = BoundsTransform { _, _ -> snap() }
private val ContainerEnter = fadeIn(tween(180, delayMillis = 70, easing = TransformEasing))
private val ContainerExit = fadeOut(tween(180, delayMillis = 35))
private val ContainerBackExit = fadeOut(tween(TransformDuration, easing = LinearEasing))
private const val PageSlideDuration = 280
private val pageSlide = tween<androidx.compose.ui.unit.IntOffset>(PageSlideDuration, easing = TransformEasing)
private val ForwardSlideEnter = slideInHorizontally(pageSlide) { it }
private val ForwardSlideExit = slideOutHorizontally(pageSlide) { -it / 4 }
private val BackSlideEnter = slideInHorizontally(pageSlide) { -it / 4 }
private val BackSlideExit = slideOutHorizontally(pageSlide) { it }

@Composable
internal fun AnimatedVisibilityScope.pageScrim(): Modifier {
    val alpha by transition.animateFloat(
        transitionSpec = { tween(PageSlideDuration, easing = TransformEasing) },
        label = "Page scrim",
    ) { if (it == EnterExitState.Visible) 0f else 0.32f }
    return Modifier.drawWithContent {
        drawContent()
        if (alpha > 0f) drawRect(Color.Black, alpha = alpha)
    }
}
private val BackgroundSceneEnter = fadeIn(BackgroundMotion.Open.tweenSpec())
private val BackgroundSceneExit = fadeOut(BackgroundMotion.Open.tweenSpec())
private val BackgroundBackEnter = fadeIn(BackgroundMotion.Return.tweenSpec())
private val BackgroundBackExit = fadeOut(BackgroundMotion.Return.tweenSpec())
internal val ContainerSceneExit = fadeOut(tween(190))

internal class ContainerTransformScene internal constructor(
    val shared: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
) {
    private class Departure(val key: Any, opacity: Float) {
        val opacity = Animatable(opacity)
    }

    private var activeDeparture by mutableStateOf<Departure?>(null)
    val departingKey: Any? get() = activeDeparture?.key

    fun departure(): Modifier = Modifier.graphicsLayer { alpha = activeDeparture?.opacity?.value ?: 1f }

    suspend fun openFrom(key: Any, navigate: () -> Boolean) {
        val departure = Departure(key, activeDeparture?.opacity?.value ?: 1f)
        activeDeparture = departure
        var navigated = false
        try {
            departure.opacity.animateTo(0.03f, tween(160, easing = TransformEasing))
            currentCoroutineContext().ensureActive()
            if (activeDeparture === departure) navigated = navigate()
        } finally {
            if (!navigated && activeDeparture === departure) resetDeparture()
        }
    }

    fun resetDeparture() {
        activeDeparture = null
    }
}

internal val LocalContainerTransformScene = compositionLocalOf<ContainerTransformScene?> { null }

@Composable
internal fun ContainerTransformNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
    crossfadeBetween: AnimatedContentTransitionScope<NavBackStackEntry>.() -> Boolean = { false },
    crossfadeOnBack: AnimatedContentTransitionScope<NavBackStackEntry>.() -> Boolean = { false },
    slideBetween: AnimatedContentTransitionScope<NavBackStackEntry>.() -> Boolean = { false },
    builder: NavGraphBuilder.(SharedTransitionScope) -> Unit,
) {
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    fun AnimatedContentTransitionScope<NavBackStackEntry>.backEnter() = when {
        motionScale?.scaleFactor == 0f || crossfadeOnBack() -> EnterTransition.None
        crossfadeBetween() -> BackgroundBackEnter
        slideBetween() -> BackSlideEnter
        else -> null
    }
    fun AnimatedContentTransitionScope<NavBackStackEntry>.backExit() = when {
        motionScale?.scaleFactor == 0f -> ExitTransition.None
        crossfadeOnBack() -> ContainerBackExit
        crossfadeBetween() -> BackgroundBackExit
        slideBetween() -> BackSlideExit
        else -> null
    }

    val backgroundStyles = remember { mutableStateMapOf<BackgroundEndpoint, BackgroundStyle>() }
    CompositionLocalProvider(LocalBackgroundStyles provides backgroundStyles) {
        SharedTransitionLayout {
            val shared = this
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = modifier,
                enterTransition = {
                    when {
                        slideBetween() -> ForwardSlideEnter
                        crossfadeBetween() -> BackgroundSceneEnter
                        else -> DefaultNavTransitions.enterTransition.invoke(this)
                    }
                },
                exitTransition = {
                    when {
                        slideBetween() -> ForwardSlideExit
                        crossfadeBetween() -> BackgroundSceneExit
                        else -> DefaultNavTransitions.exitTransition.invoke(this)
                    }
                },
                popEnterTransition = {
                    backEnter() ?: DefaultNavTransitions.enterTransition.invoke(this)
                },
                popExitTransition = {
                    backExit() ?: DefaultNavTransitions.exitTransition.invoke(this)
                },
                predictivePopEnterTransition = { edge ->
                    backEnter() ?: DefaultNavTransitions.predictivePopEnterTransition.invoke(this, edge)
                },
                predictivePopExitTransition = { edge ->
                    backExit() ?: DefaultNavTransitions.predictivePopExitTransition.invoke(this, edge)
                },
            ) { builder(shared) }
        }
    }
}

@Composable
internal fun ProvideContainerTransform(
    shared: SharedTransitionScope,
    visibility: AnimatedVisibilityScope,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val motionEnabled = enabled && rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor != 0f
    val scene = remember(shared, visibility, motionEnabled) {
        if (motionEnabled) ContainerTransformScene(shared, visibility) else null
    }
    LaunchedEffect(scene, visibility.transition.targetState) {
        if (visibility.transition.targetState == EnterExitState.Visible) scene?.resetDeparture()
    }
    CompositionLocalProvider(LocalContainerTransformScene provides scene, content = content)
}

@Composable
internal fun rememberContainerTransform(key: Any): ContainerTransform? {
    val scene = LocalContainerTransformScene.current ?: return null
    val content = with(scene.shared) { rememberSharedContentState(key) }
    return remember(scene, content) { ContainerTransform(scene, content) }
}

internal class ContainerTransform internal constructor(
    private val scene: ContainerTransformScene,
    private val content: SharedTransitionScope.SharedContentState,
) {
    fun bounds(shape: Shape): Modifier = with(scene.shared) {
        val transition = scene.visibility.transition
        val isNavigating = transition.currentState != transition.targetState || transition.isRunning
        val bounds = Modifier.sharedBounds(
            sharedContentState = content,
            animatedVisibilityScope = scene.visibility,
            enter = ContainerEnter,
            exit = ContainerExit,
            boundsTransform = if (isNavigating) ContainerBounds else SnapContainerBounds,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillBounds),
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
        if (scene.departingKey != content.key) bounds else bounds.renderInSharedTransitionScopeOverlay(
            renderInOverlay = { scene.departingKey == content.key && !isTransitionActive },
        )
    }
}

/**
 * Coordinates post-transition secondary chrome reveal across container-transform pages.
 *
 * Chrome remains measured at its definitive Frame-0 bounds while hidden (`alpha = 0f`) during the
 * hero transition, then fades in with a crisp 40 ms per-slot stagger once the route reaches
 * [Lifecycle.State.RESUMED]. When a page is not opened via a container transform, every modifier
 * is a no-op.
 */
@Immutable
internal class ContainerChromeReveal internal constructor(
    private val progress: State<Float>?,
) {
    fun chrome(slot: Int = 0): Modifier {
        val state = progress ?: return Modifier
        val clampedSlot = slot.coerceIn(0, ChromeMaxStaggerSlot)
        return Modifier.graphicsLayer {
            alpha = chromeSlotAlpha(state.value, clampedSlot)
        }
    }

    fun backdrop(color: Color): Modifier {
        val state = progress ?: return Modifier.background(color)
        return Modifier.drawBehind {
            drawRect(color, alpha = ChromeEnterEasing.transform(state.value.coerceIn(0f, 1f)))
        }
    }
}

private fun chromeSlotAlpha(totalProgress: Float, slot: Int): Float {
    val elapsedMs = totalProgress * ChromeTotalRevealMs
    val startMs = slot * ChromeStaggerStepMs
    val localT = ((elapsedMs - startMs) / ChromeFadeDurationMs).coerceIn(0f, 1f)
    return ChromeEnterEasing.transform(localT)
}

@Composable
internal fun rememberContainerChromeReveal(): ContainerChromeReveal {
    val scene = LocalContainerTransformScene.current ?: return remember { ContainerChromeReveal(null) }
    var revealed by rememberSaveable { mutableStateOf(false) }
    if (revealed) return remember { ContainerChromeReveal(null) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val progress = remember(scene) { Animatable(0f) }
    LaunchedEffect(lifecycle, progress) {
        // NavHost resumes this entry after the shared transition settles, including after a cancelled Back.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            progress.animateTo(1f, tween(ChromeTotalRevealMs, easing = LinearEasing))
            revealed = true
        }
    }
    val state = progress.asState()
    return remember(state) { ContainerChromeReveal(state) }
}

@Composable
internal fun rememberContainerEnterReveal(totalMillis: Int, startFraction: Float): Modifier {
    val scene = LocalContainerTransformScene.current ?: return Modifier
    val delayMillis = (totalMillis * startFraction).roundToInt()
    val alpha = scene.visibility.transition.animateFloat(
        transitionSpec = {
            if (initialState == EnterExitState.PreEnter && targetState == EnterExitState.Visible) {
                tween(totalMillis - delayMillis, delayMillis, easing = FastOutSlowInEasing)
            } else {
                snap()
            }
        },
        label = "ContainerEnterReveal",
    ) { if (it == EnterExitState.PreEnter) 0f else 1f }
    return Modifier.graphicsLayer { this.alpha = alpha.value }
}

@Composable
internal fun rememberContainerChromeOpacity(): State<Float>? {
    val scene = LocalContainerTransformScene.current ?: return null
    var revealed by rememberSaveable { mutableStateOf(false) }
    if (revealed) return null

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val opacity = remember(scene) { Animatable(0f) }
    LaunchedEffect(lifecycle, opacity) {
        // NavHost resumes this entry after the shared transition settles, including after a cancelled Back.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            opacity.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            revealed = true
        }
    }
    return opacity.asState()
}

@Composable
internal fun isContainerTransformSettled(): Boolean {
    val scene = LocalContainerTransformScene.current ?: return true
    val transition = scene.visibility.transition
    return transition.currentState == EnterExitState.Visible &&
        transition.targetState == EnterExitState.Visible &&
        !scene.shared.isTransitionActive
}
