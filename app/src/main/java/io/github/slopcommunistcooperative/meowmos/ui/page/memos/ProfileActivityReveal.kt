package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusIconButton
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import kotlin.math.roundToInt

private val ActivityCommitDistance = 160.dp
private val ActivityDragSpec = snap<Float>()
private val ActivityPullSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 750f)
private val ActivityOpenSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 500f)
private const val ActivityPreviewFraction = 0.32f

@Composable
internal fun ProfileActivityReveal(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    activity: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    val threshold = with(LocalDensity.current) { ActivityCommitDistance.toPx() }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var followBottom by remember { mutableStateOf(false) }
    var pullDistance by remember { mutableFloatStateOf(0f) }
    val drag = pullDistance / threshold
    val approach = drag.coerceAtMost(1f)
    val beyondThreshold = drag - approach
    // Match the slope at the threshold, then add progressively less travel as the pull continues.
    val preview = 0.4f * approach / (1f + approach) + 0.12f * beyondThreshold / (1.2f + beyondThreshold)
    val dragging = pullDistance > 0f
    val fraction by animateFloatAsState(
        targetValue = if (revealed) 1f - preview else preview,
        animationSpec = when {
            dragging -> ActivityDragSpec
            revealed && followBottom -> ActivityOpenSpring
            else -> ActivityPullSpring
        },
        label = "Activity reveal",
    )
    val downwardPull by animateFloatAsState(
        targetValue = if (revealed) preview * threshold else 0f,
        animationSpec = if (dragging) ActivityDragSpec else ActivityPullSpring,
        label = "Activity dismiss pull",
    )
    val showPanel by remember { derivedStateOf { revealed || pullDistance > 0f || fraction > 0.001f } }
    val armed by remember(threshold) { derivedStateOf { pullDistance >= threshold } }

    fun settle(open: Boolean) {
        pullDistance = 0f
        followBottom = open && !revealed
        revealed = open
    }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.maxValue.takeIf { followBottom } }.collect { end ->
            if (end != null && end != Int.MAX_VALUE) {
                // Keep the growing section in view without interrupting the active drag.
                scrollState.dispatchRawDelta((end - scrollState.value).toFloat())
            }
        }
    }

    val pull = remember(threshold, haptics) {
        object : NestedScrollConnection {
            private val direction: Float get() = if (revealed) 1f else -1f
            private var startedAtTop: Boolean? = null

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (revealed && (startedAtTop != true || scrollState.canScrollBackward)) return Offset.Zero
                // Use only the drag left over at the appropriate edge of the Me page.
                val delta = available.y * direction
                if (delta <= 0f) return Offset.Zero
                updatePull(delta)
                return Offset(0f, available.y)
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (revealed) {
                    if (startedAtTop == null) startedAtTop = !scrollState.canScrollBackward
                    followBottom = false
                }
                val delta = available.y * direction
                if (pullDistance == 0f || delta >= 0f) return Offset.Zero
                val rewind = delta.coerceAtLeast(-pullDistance)
                updatePull(rewind)
                return Offset(0f, rewind * direction)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                startedAtTop = null
                if (pullDistance == 0f) return Velocity.Zero
                settle(open = if (armed) !revealed else revealed)
                return Velocity(0f, available.y)
            }

            private fun updatePull(delta: Float) {
                val wasArmed = armed
                pullDistance = (pullDistance + delta).coerceAtLeast(0f)
                followBottom = !revealed && pullDistance > 0f
                if (armed && !wasArmed) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }
        }
    }

    BackHandler(enabled = revealed) { settle(open = false) }

    val activityLabel = stringResource(R.string.activity)
    BoxWithConstraints(modifier) {
        val viewportHeight = constraints.maxHeight
        Layout(
            modifier = Modifier.fillMaxSize()
                .nestedScroll(pull)
                .semantics {
                    if (!revealed) customActions = listOf(CustomAccessibilityAction(activityLabel) {
                        settle(open = true)
                        true
                    })
                }
                .verticalScroll(scrollState, overscrollEffect = null)
                .graphicsLayer { translationY = downwardPull.coerceAtLeast(0f) }
                .padding(contentPadding)
                .padding(start = KubusSpacing.PageInset, end = KubusSpacing.PageInset, top = KubusSpacing.Sm),
            content = {
                Column(content = content)
                if (showPanel) {
                    ProfileActivityCard(
                        title = activityLabel,
                        fraction = { fraction.coerceIn(0f, 1f) },
                        onClose = if (revealed) ({ settle(open = false) }) else null,
                        activity = activity,
                    )
                }
            },
        ) { measurables, constraints ->
            val childConstraints = constraints.copy(minHeight = 0)
            val profile = measurables[0].measure(childConstraints)
            val panel = measurables.getOrNull(1)?.measure(childConstraints)
            val panelHeight = panel?.height ?: 0
            val padding = contentPadding.calculateTopPadding().roundToPx() +
                contentPadding.calculateBottomPadding().roundToPx() + KubusSpacing.Sm.roundToPx()
            val freeSpace = (viewportHeight - padding - profile.height - panelHeight).coerceAtLeast(0)
            // A short page previews at the bottom edge, then lets the card rise into the page's normal spacing.
            val landing = ((fraction - ActivityPreviewFraction) / (1f - ActivityPreviewFraction)).coerceIn(0f, 1f)
            val panelTop = profile.height + if (panel == null) 0 else (freeSpace * (1f - landing)).roundToInt()
            layout(constraints.maxWidth, (panelTop + panelHeight).coerceAtLeast(constraints.minHeight)) {
                profile.placeRelative(0, 0)
                panel?.placeRelative(0, panelTop)
            }
        }
    }
}

@Composable
private fun ProfileActivityCard(
    title: String,
    fraction: () -> Float,
    onClose: (() -> Unit)?,
    activity: @Composable () -> Unit,
) {
    Box(
        Modifier.clipToBounds()
            .layout { measurable, constraints ->
                val section = measurable.measure(constraints)
                val height = (section.height * fraction()).roundToInt()
                layout(section.width, height) { section.placeRelative(0, 0) }
            }
            .graphicsLayer { alpha = LinearOutSlowInEasing.transform(fraction()) }
            .padding(top = KubusSpacing.Lg)
            .then(if (onClose != null) Modifier else Modifier.clearAndSetSemantics {}),
    ) {
        Surface(Modifier.fillMaxWidth(), color = KubusTheme.colors.cardSurface, shape = KubusCardShape) {
            Column(Modifier.padding(KubusSpacing.Lg), verticalArrangement = Arrangement.spacedBy(KubusSpacing.Sm)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (onClose != null) {
                        KubusIconButton(onClick = onClose, tonal = true) {
                            Icon(painterResource(R.drawable.symbol_close), stringResource(R.string.close))
                        }
                    }
                }
                activity()
            }
        }
    }
}
