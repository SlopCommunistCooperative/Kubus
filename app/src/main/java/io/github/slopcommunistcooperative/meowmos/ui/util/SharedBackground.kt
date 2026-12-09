@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.slopcommunistcooperative.meowmos.ui.util

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframesWithSpline
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp

internal enum class BackgroundMotion(private val durationMillis: Int, private val easing: Easing) {
    Open(420, CubicBezierEasing(0.42f, 0f, 0.25f, 1f)),
    // Under constant acceleration from rest, distance is proportional to elapsed time squared.
    Return(360, Easing { t -> t * t });

    fun <T> tweenSpec() = tween<T>(durationMillis, easing = easing)
    val bounds = BoundsTransform { start, end ->
        val travel = end.center - start.center
        // Bow by 10% of the travel distance at mid-path, including for axis-aligned endpoints.
        // Flip the normal on return so the surface retraces the same arc.
        val normal = Offset(travel.y, -travel.x) * (if (this == Open) 1f else -1f)
        keyframesWithSpline {
            durationMillis = this@BackgroundMotion.durationMillis
            start at 0
            for (step in 1 until 8) {
                val time = durationMillis * step / 8
                val t = easing.transform(time.toFloat() / durationMillis)
                val bend = normal * (0.4f * t * (1f - t))
                lerp(start, end, t).translate(bend) at time
            }
            end at durationMillis
        }
    }
}

private fun EnterExitState.backgroundMotion(isDestination: Boolean) =
    if ((this == EnterExitState.Visible) == isDestination) BackgroundMotion.Open else BackgroundMotion.Return

internal data class BackgroundEndpoint(val key: Any, val isDestination: Boolean)

internal class BackgroundStyle(val shape: () -> CornerBasedShape, val color: () -> Color) {
    var size by mutableStateOf(IntSize.Zero)
}

internal val LocalBackgroundStyles = compositionLocalOf { mutableStateMapOf<BackgroundEndpoint, BackgroundStyle>() }

private fun CacheDrawScope.interpolateCorners(from: BackgroundStyle, to: BackgroundStyle, t: Float): CornerBasedShape {
    val start = from.shape()
    val end = to.shape()
    // Resolve percentage corners against the resting bounds, even while the paint layer resizes.
    fun radius(corner: CornerSize, bounds: IntSize) =
        corner.toPx(bounds.toSize(), this).coerceAtMost(minOf(bounds.width, bounds.height) / 2f)
    fun corner(a: CornerSize, b: CornerSize) = CornerSize(lerp(radius(a, from.size), radius(b, to.size), t))
    return end.copy(
        corner(start.topStart, end.topStart), corner(start.topEnd, end.topEnd),
        corner(start.bottomEnd, end.bottomEnd), corner(start.bottomStart, end.bottomStart),
    )
}

/** Pair two surfaces by key. Only the empty paint layer participates in shared measurement. */
@Composable
internal fun SharedBackground(
    key: Any?,
    shape: CornerBasedShape,
    color: Color,
    modifier: Modifier = Modifier,
    isDestination: Boolean = false,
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
        val motion = scene.visibility.transition.targetState.backgroundMotion(isDestination)
        val visibility = if (sharedState.isMatchFound) scene.visibility.transition.animateFloat(
            transitionSpec = { targetState.backgroundMotion(isDestination).tweenSpec() },
            label = "Surface appearance",
        ) { if (it == EnterExitState.Visible) 1f else 0f } else null

        Box(modifier.onSizeChanged { style.size = it }, propagateMinConstraints = true) {
            Spacer(Modifier.matchParentSize()
                .sharedElement(sharedState, scene.visibility, boundsTransform = motion.bounds)
                .drawWithCache {
                    val other = styles[peer]
                    val t = visibility?.value ?: 1f
                    val paintShape = if (other == null || t >= 1f) shape else interpolateCorners(other, style, t)
                    val outline = paintShape.createOutline(size, layoutDirection, this)
                    val fill = if (other == null) color else lerp(other.color(), color, t)
                    onDrawBehind { drawOutline(outline, fill) }
                })
            // Foreground stays at its own layout coordinates, above the travelling fill.
            Box(Modifier.renderInSharedTransitionScopeOverlay(
                zIndexInOverlay = 1f, renderInOverlay = { sharedState.isMatchFound && isTransitionActive },
            ).graphicsLayer {
                alpha = if (isTransitionActive) visibility?.value ?: 1f else 1f
            }, propagateMinConstraints = true) { content() }
        }
    }
}
