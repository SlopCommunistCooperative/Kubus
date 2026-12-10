package io.github.slopcommunistcooperative.meowmos.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusInsetItemShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme

internal class MemoMenuAction(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val onClick: () -> Unit,
)

@Composable
internal fun MemoOverflowMenu(
    onDelete: (() -> Unit)? = null,
    onArchive: (() -> Unit)? = null,
    actions: () -> List<MemoMenuAction>,
) {
    var expanded by remember { mutableStateOf(false) }
    val menuActions = actions()
    if (menuActions.isEmpty() && onArchive == null && onDelete == null) return
    Box {
        ActionIconButton(label = stringResource(R.string.more_options), onClick = { expanded = true }) {
            Icon(ImageVector.vectorResource(R.drawable.symbol_more_vert), contentDescription = null)
        }
        MemoMenuPopup(expanded = expanded, onDismissRequest = { expanded = false }) {
            val itemPadding = Modifier.padding(horizontal = KubusSpacing.Xs)
            val labelPadding = Modifier.padding(start = KubusSpacing.Sm)
            menuActions.forEach { action ->
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                    text = { Text(stringResource(action.label), modifier = labelPadding) },
                    shape = KubusInsetItemShape,
                    modifier = itemPadding,
                    leadingIcon = {
                        Icon(ImageVector.vectorResource(action.icon), contentDescription = null)
                    },
                )
            }
            if (onArchive != null || onDelete != null) {
                if (menuActions.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                    )
                }
                if (onArchive != null) {
                    DropdownMenuItem(
                        onClick = {
                            expanded = false
                            onArchive()
                        },
                        text = { Text(stringResource(R.string.archive), modifier = labelPadding) },
                        shape = KubusInsetItemShape,
                        modifier = itemPadding,
                        leadingIcon = {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_archive), contentDescription = null)
                        },
                    )
                }
                if (onDelete != null) {
                    DropdownMenuItem(
                        onClick = {
                            expanded = false
                            onDelete()
                        },
                        text = { Text(stringResource(R.string.delete), modifier = labelPadding) },
                        shape = KubusInsetItemShape,
                        modifier = itemPadding,
                        leadingIcon = {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_delete), contentDescription = null)
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.error,
                            leadingIconColor = MaterialTheme.colorScheme.error,
                        ),
                    )
                }
            }
        }
    }
}

private const val MenuExpandMillis = 200
private const val MenuOpenMillis = 400
private const val MenuCloseMillis = 233
private const val MenuFadeMillis = 83
private val MenuExpandEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val MenuSettleEasing = CubicBezierEasing(0.36f, 0f, 0.33f, 1f)
private val MenuCloseEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MemoMenuPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = expanded
    if (!visibility.currentState && !visibility.targetState && visibility.isIdle) return

    val transition = updateTransition(visibility, label = "Memo menu")
    val scale = transition.animateFloat(transitionSpec = {
        if (targetState) keyframes {
            durationMillis = MenuOpenMillis
            0.5f at 0 using MenuExpandEasing
            1.02f at MenuExpandMillis using MenuSettleEasing
        } else tween(MenuCloseMillis, easing = MenuCloseEasing)
    }, label = "Menu scale") { if (it) 1f else 0.5f }
    val opacity = transition.animateFloat(transitionSpec = {
        tween(MenuFadeMillis, delayMillis = if (targetState) 0 else MenuCloseMillis - MenuFadeMillis, easing = LinearEasing)
    }, label = "Menu opacity") { if (it) 1f else 0f }
    val expansion = transition.animateFloat(transitionSpec = {
        tween(if (targetState) MenuExpandMillis else 0, easing = LinearEasing)
    }, label = "Menu expansion") { if (it) 1f else 0f }
    val position = MenuDefaults.rememberDropdownMenuPopupPositionProvider(MenuAnchorPosition.Below)
    val fill = KubusTheme.colors.menuSurface

    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismissRequest,
        properties = MenuDefaults.DefaultMenuProperties,
    ) {
        Box(Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            alpha = opacity.value
            transformOrigin = position.transformOrigin
        }) {
            Box(
                Modifier.matchParentSize().graphicsLayer {
                    val stretch = menuStretch(expansion.value)
                    scaleX = 1f - stretch / 2f
                    scaleY = 1f + stretch
                    transformOrigin = position.transformOrigin
                }.background(fill, KubusCardShape),
            )
            Column(
                Modifier.clip(KubusCardShape).width(IntrinsicSize.Max)
                    .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                content = content,
            )
        }
    }
}

private fun menuStretch(progress: Float): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    val before = (progress - 0.02f).coerceAtLeast(0f)
    val after = (progress + 0.02f).coerceAtMost(1f)
    val speed = (MenuExpandEasing.transform(after) - MenuExpandEasing.transform(before)) / (after - before)
    return 0.07f * (speed / 2f).coerceAtMost(1f) * (4f * progress * (1f - progress))
}
