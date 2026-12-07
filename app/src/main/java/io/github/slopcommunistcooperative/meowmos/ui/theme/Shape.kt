package io.github.slopcommunistcooperative.meowmos.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

internal fun KubusSquircle(radius: Dp): CornerBasedShape = CornerSize(radius).let {
    SquircleShape(it, it, it, it)
}

private val KubusCardRadius = 20.dp
internal val KubusCardShape = KubusSquircle(KubusCardRadius)
internal val KubusInsetItemShape = KubusSquircle(KubusCardRadius - KubusSpacing.Sm)
internal val KubusPillShape = KubusSquircle(100.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun rememberPressedShape(
    interactionSource: InteractionSource,
    shape: CornerBasedShape,
    pressedCorner: CornerSize = MaterialTheme.shapes.medium.topStart,
): CornerBasedShape {
    val pressed by interactionSource.collectIsPressedAsState()
    val animation by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "Pressed shape",
    )
    val fraction = animation.coerceIn(0f, 1f)
    val pressedShape = remember(shape, pressedCorner) { shape.copy(pressedCorner) }
    return remember(shape, pressedShape, fraction) { shape.morphCorners(pressedShape, fraction) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun kubusButtonShapes(
    shape: CornerBasedShape = KubusPillShape,
    pressedShape: CornerBasedShape = MaterialTheme.shapes.medium,
) = ButtonDefaults.shapes(shape = shape, pressedShape = pressedShape)

private fun CornerBasedShape.morphCorners(target: CornerBasedShape, fraction: Float): CornerBasedShape {
    if (fraction <= 0f) return this
    if (fraction >= 1f) return target
    fun CornerSize.toward(end: CornerSize) = object : CornerSize {
        override fun toPx(shapeSize: Size, density: Density): Float {
            val limit = shapeSize.minDimension / 2f
            return lerp(
                this@toward.toPx(shapeSize, density).coerceAtMost(limit),
                end.toPx(shapeSize, density).coerceAtMost(limit),
                fraction,
            )
        }
    }
    return copy(topStart.toward(target.topStart), topEnd.toward(target.topEnd),
        bottomEnd.toward(target.bottomEnd), bottomStart.toward(target.bottomStart))
}

private class SquircleShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {
    override fun lerp(other: Any?, t: Float): CornerBasedShape? =
        if (other is SquircleShape) morphCorners(other, t) else null

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = SquircleShape(topStart, topEnd, bottomEnd, bottomStart)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        val w = size.width
        val h = size.height
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) {
            return Outline.Rectangle(Rect(0f, 0f, w, h))
        }
        val isLtr = layoutDirection == LayoutDirection.Ltr
        val limit = size.minDimension / 2f
        val topLeft = minOf(limit, if (isLtr) topStart else topEnd)
        val topRight = minOf(limit, if (isLtr) topEnd else topStart)
        val bottomRight = minOf(limit, if (isLtr) bottomEnd else bottomStart)
        val bottomLeft = minOf(limit, if (isLtr) bottomStart else bottomEnd)
        return Outline.Generic(Path().apply {
            moveTo(topLeft, 0f)
            corner(w, 0f, topRight, 1f, 0f)
            corner(w, h, bottomRight, 0f, 1f)
            corner(0f, h, bottomLeft, -1f, 0f)
            corner(0f, 0f, topLeft, 0f, -1f)
            close()
        })
    }
}

// Mirrored cubics meet diagonally with matching curvature and join straight edges at zero curvature.
private fun Path.corner(x: Float, y: Float, r: Float, dx: Float, dy: Float) {
    lineTo(x - dx * r, y - dy * r)
    if (r == 0f) return
    val a = r * 0.78f
    val b = r * 0.54f
    val m = b / 2f
    cubicTo(
        x - dx * a, y - dy * a,
        x - dx * b, y - dy * b,
        x - (dx + dy) * m, y + (dx - dy) * m,
    )
    cubicTo(
        x - dy * b, y + dx * b,
        x - dy * a, y + dx * a,
        x - dy * r, y + dx * r,
    )
}

val KubusShapes = Shapes(
    extraSmall = KubusSquircle(4.dp),
    small = KubusSquircle(8.dp),
    medium = KubusSquircle(12.dp),
    large = KubusCardShape,
    extraLarge = KubusSquircle(28.dp),
)
