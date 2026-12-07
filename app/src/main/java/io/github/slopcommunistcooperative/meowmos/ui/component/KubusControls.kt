package io.github.slopcommunistcooperative.meowmos.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSquircle
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape

private val SpaceInsetShape = KubusSquircle(12.dp)
private val ModeInsetShape = KubusSquircle(8.dp)

@Composable
internal fun KubusMark(modifier: Modifier = Modifier) {
    Box(modifier.size(36.dp).background(KubusCobalt), contentAlignment = Alignment.Center) {
        Box(Modifier.size(14.dp).background(MaterialTheme.colorScheme.tertiary))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KubusPageTopBar(
    @StringRes title: Int,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val surface = MaterialTheme.colorScheme.surface
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Md),
            ) {
                KubusMark()
                Text(
                    stringResource(title),
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = navigationIcon,
        actions = {
            Row(
                Modifier.padding(end = KubusSpacing.Md),
                horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = surface, scrolledContainerColor = surface),
    )
}

@Composable
internal fun KubusPageFilterRail(content: LazyListScope.() -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = KubusSpacing.PageInset, vertical = KubusSpacing.Sm),
        horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KubusIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shapes = IconButtonDefaults.shapes(shape = CircleShape),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (tonal) scheme.surfaceContainerLow else KubusTheme.colors.cardSurface,
            contentColor = scheme.onSurface,
            disabledContainerColor = scheme.surfaceContainerLow,
            disabledContentColor = scheme.onSurfaceVariant,
        ),
        content = content,
    )
}

internal fun MemoEntity.isFamilyMemo(): Boolean =
    !space.isNullOrBlank() || visibility != MemoVisibility.PRIVATE

@Composable
internal fun KubusSegments(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) = KubusSegmentTrack(modifier, compact) {
    labels.forEachIndexed { index, label ->
        KubusSegment(
            selected = index == selectedIndex,
            onClick = { onSelect(index) },
            modifier = if (compact) Modifier else Modifier.weight(1f),
            compact = compact,
        ) {
            Text(
                label, Modifier.padding(horizontal = if (compact) 12.dp else 4.dp),
                style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun KubusSegmentTrack(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier,
        shape = if (compact) MaterialTheme.shapes.medium else KubusCardShape,
        color = scheme.surfaceContainer,
    ) {
        Row(
            (if (compact) Modifier else Modifier.fillMaxWidth())
                .selectableGroup().padding(if (compact) 4.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 4.dp),
            content = content,
        )
    }
}

@Composable
internal fun KubusSegment(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = rememberPressedShape(interactionSource, if (compact) ModeInsetShape else SpaceInsetShape,
            MaterialTheme.shapes.extraSmall.topStart),
        interactionSource = interactionSource,
        color = when {
            !selected -> Color.Transparent
            compact -> KubusTheme.colors.cardSurface
            else -> KubusCobalt
        },
        contentColor = when {
            !selected -> scheme.onSurfaceVariant
            compact -> scheme.onSurface
            else -> Color.White
        },
    ) {
        Box(Modifier.heightIn(min = if (compact) 32.dp else 40.dp), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
internal fun KubusFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    unselectedColor: Color = KubusTheme.colors.cardSurface,
) = CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        selected = selected,
        onClick = onClick,
        shape = rememberPressedShape(interactionSource, KubusPillShape, MaterialTheme.shapes.small.topStart),
        interactionSource = interactionSource,
        color = if (selected) scheme.tertiary else unselectedColor,
        contentColor = if (selected) scheme.onTertiary else scheme.onSurface,
    ) {
        Box(Modifier.heightIn(min = 32.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
