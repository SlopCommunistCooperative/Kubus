@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.slopcommunistcooperative.meowmos.ui.util

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.DefaultNavTransitions
import androidx.navigation.compose.NavHost

private const val TransformDuration = 320
private val TransformEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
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

internal class ContainerTransformScene internal constructor(
    val shared: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
)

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
    CompositionLocalProvider(LocalContainerTransformScene provides scene, content = content)
}

@Composable
internal fun isContainerTransformSettled(): Boolean {
    val scene = LocalContainerTransformScene.current ?: return true
    val transition = scene.visibility.transition
    return transition.currentState == EnterExitState.Visible &&
        transition.targetState == EnterExitState.Visible &&
        !scene.shared.isTransitionActive
}
