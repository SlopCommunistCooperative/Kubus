@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.slopcommunistcooperative.meowmos.ui.util

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val StandardExpressiveEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val SnapBounds = BoundsTransform { _, _ -> snap() }
private const val CurveSamples = 28

/**
 * Timing and physics configuration for [SharedBackground] container transitions.
 *
 * Defaults follow Material 3 Expressive fast-spatial motion with asymmetric arc paths:
 * - **Open**: 440 ms curved arc (bows clockwise in screen space — e.g. left-then-up from a bottom-right FAB);
 *   color transitions in the first 40%, foreground crossfades in the first 30%.
 * - **Return**: 400 ms continuous additive superposition of a damped spring (quick expressive bounce)
 *   and the opposite-side curved arc (e.g. right-then-down back into the FAB); color transitions
 *   throughout the return, outgoing foreground fades out in the first 30%, and returning destination
 *   foreground fades in during the last 30%.
 */
@Immutable
internal data class SharedBackgroundSpec(
    val openDurationMillis: Int = 440,
    val returnDurationMillis: Int = 400,
    val openColorFraction: Float = 0.4f,
    val returnColorEasing: Easing = StandardExpressiveEasing,
    val contentFadeFraction: Float = 0.3f,
    val arcBendFactor: Float = 0.14f,
    val returnDampingRatio: Float = 0.80f,
    val contentScale: ContentScale = ContentScale.Fit,
    val jellyStretch: Float = 0f,
    val jellyVerticalOnly: Boolean = false,
    val openCompanionRevealStartFraction: Float = 0.6f,
)

internal object SharedBackgroundDefaults {
    val Spec = SharedBackgroundSpec()
    val NewMemoSpec = Spec.copy(
        returnColorEasing = CubicBezierEasing(0.4f, 0f, 0.6f, 1f),
        jellyStretch = 0.14f,
    )
    val MemoDetailSpec = Spec.copy(arcBendFactor = 0f, jellyStretch = 0.07f, jellyVerticalOnly = true)
    val MosaicMemoDetailSpec = Spec.copy(jellyStretch = MemoDetailSpec.jellyStretch)
    val TopBarSpec = SharedBackgroundSpec(
        returnColorEasing = CubicBezierEasing(0.1f, 0.42f, 0.35f, 1f),
        arcBendFactor = 0f,
        jellyStretch = 0.07f,
    )
}

/**
 * Evaluates a continuous underdamped spring response on [u] in `[0, 1]` that reaches `1f` around
 * `u ≈ 0.58`, overshoots smoothly, and settles at `1f` with zero velocity discontinuity.
 */
private fun underdampedSpringProgress(u: Float, dampingRatio: Float): Float {
    if (u <= 0f) return 0f
    if (u >= 1f) return 1f
    val zeta = dampingRatio.coerceIn(0.35f, 0.99f).toDouble()
    val omegaD = 1.48 * PI
    val alpha = zeta / sqrt(1.0 - zeta * zeta) * omegaD
    val raw = 1.0 - exp(-alpha * u) * (cos(omegaD * u) + (alpha / omegaD) * sin(omegaD * u))
    val endResidual = exp(-alpha) * (cos(omegaD) + (alpha / omegaD) * sin(omegaD))
    return (raw + endResidual * u * u).toFloat()
}

/**
 * Superimposes an additive perpendicular arc onto a smooth position + size transition.
 * Spring overshoot adds a small compression, limited to height for vertical-only jelly.
 */
private fun sampleAdditiveRect(
    start: Rect,
    end: Rect,
    progress: Float,
    normal: Offset,
    verticalOnly: Boolean,
): Rect {
    val clamped = progress.coerceIn(0f, 1f)
    val arcOffset = normal * (clamped * (1f - clamped))
    val center = lerp(start.center, end.center, progress) + arcOffset
    val size = if (progress <= 1f) {
        Size(
            width = lerp(start.width, end.width, progress),
            height = lerp(start.height, end.height, progress),
        )
    } else {
        val scale = (2f - progress).coerceAtLeast(0.95f)
        Size(
            width = if (verticalOnly) end.width else end.width * scale,
            height = end.height * scale,
        )
    }
    return Rect(
        left = center.x - size.width / 2f,
        top = center.y - size.height / 2f,
        right = center.x + size.width / 2f,
        bottom = center.y + size.height / 2f,
    )
}

internal enum class BackgroundMotion {
    Open,
    Return;

    fun durationMillis(spec: SharedBackgroundSpec = SharedBackgroundDefaults.Spec): Int =
        when (this) {
            Open -> spec.openDurationMillis
            Return -> spec.returnDurationMillis
        }

    fun <T> tweenSpec(spec: SharedBackgroundSpec = SharedBackgroundDefaults.Spec): TweenSpec<T> =
        tween(durationMillis = durationMillis(spec), easing = StandardExpressiveEasing)

    fun <T> colorTweenSpec(spec: SharedBackgroundSpec = SharedBackgroundDefaults.Spec): TweenSpec<T> =
        when (this) {
            Open -> tween(
                durationMillis = (spec.openDurationMillis * spec.openColorFraction).roundToInt(),
                easing = StandardExpressiveEasing,
            )
            Return -> tween(durationMillis = spec.returnDurationMillis, easing = spec.returnColorEasing)
        }

    fun <T> contentFadeSpec(
        entering: Boolean,
        spec: SharedBackgroundSpec = SharedBackgroundDefaults.Spec,
    ): TweenSpec<T> {
        val total = durationMillis(spec)
        val fadeDuration = (total * spec.contentFadeFraction).roundToInt()
        val delay = if (this == Return && entering) total - fadeDuration else 0
        return tween(durationMillis = fadeDuration, delayMillis = delay, easing = StandardExpressiveEasing)
    }

    fun pathProgress(u: Float, spec: SharedBackgroundSpec): Float = when (this) {
        Open -> StandardExpressiveEasing.transform(u)
        Return -> underdampedSpringProgress(u, spec.returnDampingRatio)
    }

    fun boundsTransform(spec: SharedBackgroundSpec = SharedBackgroundDefaults.Spec): BoundsTransform =
        BoundsTransform { start, end ->
            val total = durationMillis(spec)
            val travel = end.center - start.center
            // 90° clockwise normal in screen coordinates creates Material's asymmetric arc loop:
            // Open (bottom-right -> center) bows left-then-up; Return (center -> bottom-right) bows right-then-down.
            val normal = Offset(travel.y, -travel.x) * (4f * spec.arcBendFactor)
            keyframes {
                durationMillis = total
                start at 0 using LinearEasing
                for (step in 1 until CurveSamples) {
                    val u = step.toFloat() / CurveSamples
                    val time = (total * u).roundToInt()
                    val progress = pathProgress(u, spec)
                    sampleAdditiveRect(start, end, progress, normal, spec.jellyVerticalOnly) at time using LinearEasing
                }
                end at total
            }
        }
}

private fun EnterExitState.backgroundMotion(isDestination: Boolean): BackgroundMotion =
    if ((this == EnterExitState.Visible) == isDestination) BackgroundMotion.Open else BackgroundMotion.Return

internal data class BackgroundEndpoint(val key: Any, val isDestination: Boolean)

private data class SharedBackgroundContentKey(val key: Any)

internal class BackgroundStyle(val shape: () -> CornerBasedShape, val color: () -> Color) {
    var size by mutableStateOf(IntSize.Zero)
    var centerInRoot by mutableStateOf(Offset.Unspecified)
}

internal val LocalBackgroundStyles = compositionLocalOf { mutableStateMapOf<BackgroundEndpoint, BackgroundStyle>() }

private fun CacheDrawScope.interpolateCorners(
    from: BackgroundStyle,
    to: BackgroundStyle,
    t: Float,
): CornerBasedShape {
    val start = from.shape()
    val end = to.shape()
    // Resolve percentage corners against resting bounds, even while the paint layer resizes.
    fun radius(corner: CornerSize, bounds: IntSize) =
        corner.toPx(bounds.toSize(), this).coerceAtMost(minOf(bounds.width, bounds.height) / 2f)
    fun corner(a: CornerSize, b: CornerSize) = CornerSize(lerp(radius(a, from.size), radius(b, to.size), t))
    return end.copy(
        topStart = corner(start.topStart, end.topStart),
        topEnd = corner(start.topEnd, end.topEnd),
        bottomEnd = corner(start.bottomEnd, end.bottomEnd),
        bottomStart = corner(start.bottomStart, end.bottomStart),
    )
}

/** Reveals destination content outside the shared surface without changing its layout. */
@Composable
internal fun rememberSharedBackgroundEnterReveal(spec: SharedBackgroundSpec): Modifier {
    val scene = LocalContainerTransformScene.current ?: return Modifier
    val total = spec.openDurationMillis
    val delay = (total * spec.openCompanionRevealStartFraction).roundToInt()
    val progress = scene.visibility.transition.animateFloat(
        transitionSpec = {
            if (initialState == EnterExitState.PreEnter && targetState == EnterExitState.Visible) {
                tween(total - delay, delayMillis = delay, easing = FastOutSlowInEasing)
            } else {
                snap()
            }
        },
        label = "SharedBackgroundCompanionReveal",
    ) { if (it == EnterExitState.PreEnter) 0f else 1f }
    return Modifier.graphicsLayer { alpha = progress.value }
}

/**
 * Pairs two surfaces across routes by [key].
 *
 * The background surface morphs shape and color between the paired endpoints along Material 3
 * Expressive asymmetric arcs, while the foreground content moves and scales uniformly (preserving
 * aspect ratio) with the shared bounds and crossfades according to [spec]. Once settled on a route,
 * bounds snap so IME or layout resizes never replay the transition.
 */
@Composable
internal fun SharedBackground(
    key: Any?,
    shape: CornerBasedShape,
    color: Color,
    modifier: Modifier = Modifier,
    isDestination: Boolean = false,
    spec: SharedBackgroundSpec = SharedBackgroundDefaults.Spec,
    content: @Composable () -> Unit,
) {
    val scene = LocalContainerTransformScene.current
    if (key == null || scene == null) {
        Box(modifier.background(color, shape), propagateMinConstraints = true) { content() }
        return
    }

    val styles = LocalBackgroundStyles.current
    val endpoint = remember(key, isDestination) { BackgroundEndpoint(key, isDestination) }
    val peer = remember(endpoint) { endpoint.copy(isDestination = !isDestination) }
    val currentShape = rememberUpdatedState(shape)
    val currentColor = rememberUpdatedState(color)
    val style = remember { BackgroundStyle({ currentShape.value }, { currentColor.value }) }
    DisposableEffect(styles, endpoint, style) {
        styles[endpoint] = style
        onDispose { if (styles[endpoint] === style) styles.remove(endpoint) }
    }

    with(scene.shared) {
        val sharedState = rememberSharedContentState(key)
        val contentState = rememberSharedContentState(remember(key) { SharedBackgroundContentKey(key) })
        val transition = scene.visibility.transition
        val isNavigating = transition.currentState != transition.targetState || transition.isRunning
        val motion = transition.targetState.backgroundMotion(isDestination)
        val boundsTransform = remember(isNavigating, motion, spec) {
            if (isNavigating) motion.boundsTransform(spec) else SnapBounds
        }

        val shapeProgress = if (sharedState.isMatchFound) transition.animateFloat(
            transitionSpec = { targetState.backgroundMotion(isDestination).tweenSpec(spec) },
            label = "SharedBackgroundShape",
        ) { if (it == EnterExitState.Visible) 1f else 0f } else null

        val colorProgress = if (sharedState.isMatchFound) transition.animateFloat(
            transitionSpec = { targetState.backgroundMotion(isDestination).colorTweenSpec(spec) },
            label = "SharedBackgroundColor",
        ) { if (it == EnterExitState.Visible) 1f else 0f } else null

        val contentProgress = if (sharedState.isMatchFound) transition.animateFloat(
            transitionSpec = {
                targetState.backgroundMotion(isDestination).contentFadeSpec(
                    entering = targetState == EnterExitState.Visible,
                    spec = spec,
                )
            },
            label = "SharedBackgroundContent",
        ) { if (it == EnterExitState.Visible) 1f else 0f } else null

        val jellyProgress = if (spec.jellyStretch > 0f && sharedState.isMatchFound) {
            transition.animateFloat(
                transitionSpec = {
                    tween(targetState.backgroundMotion(isDestination).durationMillis(spec), easing = LinearEasing)
                },
                label = "SharedBackgroundJelly",
            ) { if (it == EnterExitState.Visible) 1f else 0f }
        } else null
        val trackCenter = if (spec.jellyStretch > 0f) {
            Modifier.onGloballyPositioned { coordinates ->
                style.centerInRoot = coordinates.positionInRoot() +
                    Offset(coordinates.size.width / 2f, coordinates.size.height / 2f)
            }
        } else Modifier

        Box(modifier.onSizeChanged { style.size = it }.then(trackCenter), propagateMinConstraints = true) {
            Spacer(
                Modifier
                    .matchParentSize()
                    .sharedElement(sharedState, scene.visibility, boundsTransform = boundsTransform)
                    .drawWithCache {
                        val other = styles[peer]
                        val shapeT = (shapeProgress?.value ?: 1f).coerceIn(0f, 1f)
                        val colorT = (colorProgress?.value ?: 1f).coerceIn(0f, 1f)
                        val paintShape = if (other == null || shapeT >= 1f) shape else interpolateCorners(other, style, shapeT)
                        val outline = paintShape.createOutline(size, layoutDirection, this)
                        val fill = if (other == null) color else lerp(other.color(), color, colorT)
                        onDrawBehind {
                            val visibility = jellyProgress?.value
                            val peerCenter = other?.centerInRoot ?: Offset.Unspecified
                            val ownCenter = style.centerInRoot
                            if (visibility == null || visibility <= 0f || visibility >= 1f ||
                                ownCenter == Offset.Unspecified || peerCenter == Offset.Unspecified || ownCenter == peerCenter
                            ) {
                                drawOutline(outline, fill)
                            } else {
                                val entering = transition.targetState == EnterExitState.Visible
                                val u = if (entering) visibility else 1f - visibility
                                val travel = if (entering) ownCenter - peerCenter else peerCenter - ownCenter
                                val step = 0.5f / CurveSamples
                                val before = (u - step).coerceAtLeast(0f)
                                val after = (u + step).coerceAtMost(1f)
                                val speed = abs(motion.pathProgress(after, spec) - motion.pathProgress(before, spec)) /
                                    (after - before)
                                val stretch = spec.jellyStretch * (speed / 2f).coerceAtMost(1f) * (4f * u * (1f - u))
                                withTransform({
                                    if (spec.jellyVerticalOnly) {
                                        scale(1f, 1f + stretch)
                                    } else {
                                        val path = motion.pathProgress(u, spec)
                                        val bend = if (path < 1f) 4f * spec.arcBendFactor * (1f - 2f * path) else 0f
                                        val tangent = travel + Offset(travel.y, -travel.x) * bend
                                        val angle = atan2(tangent.y, tangent.x) * (180f / PI.toFloat())
                                        rotate(angle)
                                        scale(1f + stretch, 1f - stretch * 0.6f)
                                        rotate(-angle)
                                    }
                                }) { drawOutline(outline, fill) }
                            }
                        }
                    },
            )
            Box(
                modifier = Modifier
                    .sharedBounds(
                        sharedContentState = contentState,
                        animatedVisibilityScope = scene.visibility,
                        enter = EnterTransition.None,
                        exit = ExitTransition.None,
                        boundsTransform = boundsTransform,
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(spec.contentScale, Alignment.Center),
                        zIndexInOverlay = 1f,
                    )
                    .graphicsLayer {
                        alpha = if (isTransitionActive && isNavigating) {
                            (contentProgress?.value ?: 1f).coerceIn(0f, 1f)
                        } else {
                            1f
                        }
                    },
                propagateMinConstraints = true,
            ) { content() }
        }
    }
}
