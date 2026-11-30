package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.component.kubusCardColors
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing

@Composable
internal fun MemoFeedPlaceholder(modifier: Modifier = Modifier, announceLoading: Boolean = true) {
    val loading = stringResource(R.string.loading)
    val pulse = if (announceLoading) {
        rememberInfiniteTransition(label = "Memo placeholders").animateFloat(
            initialValue = 1f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "Placeholder contrast",
        )
    } else null
    Column(
        modifier = modifier.padding(horizontal = KubusSpacing.PageInset, vertical = KubusSpacing.Sm).then(
            if (announceLoading) Modifier.semantics {
                contentDescription = loading
                liveRegion = LiveRegionMode.Polite
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            } else Modifier,
        ),
        verticalArrangement = Arrangement.spacedBy(KubusSpacing.Lg),
    ) {
        repeat(3) { index ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = KubusCardShape,
                colors = kubusCardColors(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(KubusSpacing.Lg).graphicsLayer { alpha = pulse?.value ?: 1f },
                    verticalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                ) {
                    PlaceholderLine(0.24f, 12)
                    PlaceholderLine(if (index == 1) 0.76f else 0.94f, 16)
                    PlaceholderLine(if (index == 1) 0.48f else 0.65f, 16)
                }
            }
        }
    }
}

@Composable
private fun PlaceholderLine(width: Float, height: Int) {
    Box(
        Modifier.fillMaxWidth(width).height(height.dp)
            .background(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall),
    )
}

private const val MemoRevealMillis = 240
private val MemoRevealEasing = CubicBezierEasing(0.2f, 0f, 0.15f, 1f)

@Composable
internal fun rememberMemoFeedReveal(loading: Boolean, hasMemos: Boolean): State<Float>? {
    var pending by remember { mutableStateOf(loading) }
    val progress = remember { Animatable(if (loading) 0f else 1f) }
    LaunchedEffect(loading, hasMemos) {
        when {
            loading -> {
                progress.snapTo(0f)
                pending = true
            }
            !hasMemos -> pending = false
            pending -> {
                if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
                    // Let the memo cards reach layout before starting the fade.
                    withFrameNanos { }
                    progress.animateTo(1f, tween(MemoRevealMillis, easing = LinearEasing))
                }
                pending = false
            }
        }
    }
    return if (pending && !loading && hasMemos) progress.asState() else null
}

internal fun Modifier.memoPlaceholderExit(progress: State<Float>, atStart: () -> Boolean): Modifier =
    graphicsLayer { alpha = if (atStart()) 1f - MemoRevealEasing.transform((progress.value * 1.5f).coerceAtMost(1f)) else 0f }

internal fun Modifier.memoArrival(progress: State<Float>?): Modifier =
    if (progress == null) this else graphicsLayer { alpha = MemoRevealEasing.transform(progress.value) }
