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
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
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

private const val TransformDuration = 320
private val TransformEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val ContainerBounds = BoundsTransform { _, _ -> tween(TransformDuration, easing = TransformEasing) }
private val ContainerEnter = fadeIn(tween(180, delayMillis = 70, easing = TransformEasing))
private val ContainerExit = fadeOut(tween(180, delayMillis = 35))
private val ContainerBackExit = fadeOut(tween(TransformDuration, easing = LinearEasing))
private val BackSlideEnter = slideInHorizontally(tween(280, easing = TransformEasing)) { -it / 4 }
private val BackSlideExit = slideOutHorizontally(tween(280, easing = TransformEasing)) { it }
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
    slideRightOnBack: AnimatedContentTransitionScope<NavBackStackEntry>.() -> Boolean = { false },
    builder: NavGraphBuilder.(SharedTransitionScope) -> Unit,
) {
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    fun AnimatedContentTransitionScope<NavBackStackEntry>.backEnter() = when {
        motionScale?.scaleFactor == 0f || crossfadeOnBack() -> EnterTransition.None
        crossfadeBetween() -> BackgroundBackEnter
        slideRightOnBack() -> BackSlideEnter
        else -> null
    }
    fun AnimatedContentTransitionScope<NavBackStackEntry>.backExit() = when {
        motionScale?.scaleFactor == 0f -> ExitTransition.None
        crossfadeOnBack() -> ContainerBackExit
        crossfadeBetween() -> BackgroundBackExit
        slideRightOnBack() -> BackSlideExit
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
                    if (crossfadeBetween()) BackgroundSceneEnter else DefaultNavTransitions.enterTransition.invoke(this)
                },
                exitTransition = {
                    if (crossfadeBetween()) BackgroundSceneExit else DefaultNavTransitions.exitTransition.invoke(this)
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
        val bounds = Modifier.sharedBounds(
            sharedContentState = content,
            animatedVisibilityScope = scene.visibility,
            enter = ContainerEnter,
            exit = ContainerExit,
            boundsTransform = ContainerBounds,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillBounds),
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
        if (scene.departingKey != content.key) bounds else bounds.renderInSharedTransitionScopeOverlay(
            renderInOverlay = { scene.departingKey == content.key && !isTransitionActive },
        )
    }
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
