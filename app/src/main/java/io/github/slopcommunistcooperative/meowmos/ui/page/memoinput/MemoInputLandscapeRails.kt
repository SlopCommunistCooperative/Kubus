package io.github.slopcommunistcooperative.meowmos.ui.page.memoinput

import android.content.res.Configuration
import android.view.Surface as AndroidSurface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.ui.component.ActionIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.memoPinIcon
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSquircle
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape

private val VerticalSegmentShape = KubusSquircle(8.dp)
private val VerticalPrimaryActionShape = KubusSquircle(16.dp)

@Composable
internal fun isCompactLandscapeEditor(): Boolean {
    val config = LocalConfiguration.current
    return config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenHeightDp < 500
}

/**
 * Returns true when the physical portrait-top edge of the device lies on the Start (left) side
 * in landscape (`Surface.ROTATION_90`), and false when it lies on the End (right) side
 * (`Surface.ROTATION_270`).
 */
@Composable
internal fun rememberPortraitTopOnStart(): Boolean {
    val view = LocalView.current
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val rotation = remember(view, context, config) {
        view.display?.rotation ?: context.display.rotation
    }
    return rotation != AndroidSurface.ROTATION_270
}

internal fun containsCjkScript(text: String): Boolean = text.any { ch ->
    val block = Character.UnicodeBlock.of(ch) ?: return@any false
    when (block) {
        Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS,
        Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A,
        Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B,
        Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C,
        Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D,
        Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS,
        Character.UnicodeBlock.HIRAGANA,
        Character.UnicodeBlock.KATAKANA,
        Character.UnicodeBlock.KATAKANA_PHONETIC_EXTENSIONS,
        Character.UnicodeBlock.HANGUL_SYLLABLES,
        Character.UnicodeBlock.HANGUL_JAMO,
        Character.UnicodeBlock.BOPOMOFO -> true
        else -> false
    }
}

private fun Modifier.rotatedVerticalLayout(clockwise: Boolean): Modifier =
    layout { measurable, constraints ->
        val swapped = Constraints(
            minWidth = constraints.minHeight,
            maxWidth = constraints.maxHeight,
            minHeight = constraints.minWidth,
            maxHeight = constraints.maxWidth,
        )
        val placeable = measurable.measure(swapped)
        val outWidth = placeable.height
        val outHeight = placeable.width
        layout(outWidth, outHeight) {
            placeable.placeWithLayer(
                x = (outWidth - placeable.width) / 2,
                y = (outHeight - placeable.height) / 2,
            ) {
                rotationZ = if (clockwise) 90f else -90f
            }
        }
    }

/**
 * Renders vertical rail typography adapted to the writing system:
 * - CJK scripts stack upright character-by-character (tategaki / 竖排).
 * - Latin and other horizontal scripts rotate 90° with swapped layout bounds.
 */
@Composable
internal fun VerticalRailText(
    text: String,
    style: TextStyle,
    color: Color,
    clockwise: Boolean,
    modifier: Modifier = Modifier,
) {
    if (containsCjkScript(text)) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-1).dp),
        ) {
            text.forEach { ch ->
                if (ch.isWhitespace()) {
                    Spacer(Modifier.height(4.dp))
                } else {
                    Text(
                        text = ch.toString(),
                        style = style,
                        color = color,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    } else {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.rotatedVerticalLayout(clockwise = clockwise),
        )
    }
}

@Composable
internal fun MemoInputSideAppBar(
    isEditMode: Boolean,
    initialized: Boolean,
    preview: Boolean,
    portraitTopOnStart: Boolean,
    onClose: () -> Unit,
    onSelectPreview: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var closeRequested by rememberSaveable { mutableStateOf(false) }
    val requestClose: () -> Unit = { closeRequested = true }
    BackHandler(onBack = requestClose)
    LaunchedEffect(initialized, closeRequested) {
        if (initialized && closeRequested) {
            closeRequested = false
            onClose()
        }
    }

    val scheme = MaterialTheme.colorScheme
    val title = stringResource(if (isEditMode) R.string.edit else R.string.new_memo)
    val clockwise = !portraitTopOnStart

    Column(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .width(56.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KubusIconButton(requestClose) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.symbol_arrow_back),
                contentDescription = stringResource(R.string.back),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(10.dp).background(scheme.tertiary))
                VerticalRailText(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    clockwise = clockwise,
                )
            }
        }
        KubusVerticalModeSwitch(
            preview = preview,
            clockwise = clockwise,
            enabled = initialized,
            onSelectPreview = onSelectPreview,
        )
    }
}

@Composable
private fun KubusVerticalModeSwitch(
    preview: Boolean,
    clockwise: Boolean,
    enabled: Boolean,
    onSelectPreview: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val labels = listOf(
        stringResource(R.string.kubus_write),
        stringResource(R.string.kubus_preview),
    )
    // Mirrors portrait KubusSegments(compact = true) token-for-token in vertical orientation.
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .selectableGroup()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            labels.forEachIndexed { index, label ->
                val selected = (index == 1) == preview
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    val interactionSource = remember { MutableInteractionSource() }
                    Surface(
                        selected = selected,
                        onClick = { onSelectPreview(index == 1) },
                        enabled = enabled,
                        shape = rememberPressedShape(
                            interactionSource = interactionSource,
                            shape = VerticalSegmentShape,
                            pressedCorner = MaterialTheme.shapes.extraSmall.topStart,
                        ),
                        interactionSource = interactionSource,
                        color = if (selected) KubusTheme.colors.cardSurface else Color.Transparent,
                        contentColor = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(min = 32.dp)
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            VerticalRailText(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                                clockwise = clockwise,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MemoInputSideActionRail(
    pinned: Boolean,
    initialized: Boolean,
    canSubmit: Boolean,
    isEditMode: Boolean,
    submitLabel: String,
    onTogglePin: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val pinLabel = stringResource(if (pinned) R.string.unpin else R.string.pin)
    val submitInteraction = remember { MutableInteractionSource() }
    val submitShape = rememberPressedShape(
        interactionSource = submitInteraction,
        shape = VerticalPrimaryActionShape,
        pressedCorner = CornerSize(10.dp),
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .width(56.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Top),
    ) {
        FilledTonalIconButton(
            onClick = onTogglePin,
            enabled = initialized,
            modifier = Modifier.size(48.dp),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (pinned) KubusCobalt else scheme.surfaceContainerLow,
                contentColor = if (pinned) Color.White else scheme.onSurface,
            ),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(memoPinIcon(pinned)),
                contentDescription = pinLabel,
                modifier = Modifier.size(20.dp),
            )
        }
        FilledIconButton(
            onClick = onSubmit,
            enabled = canSubmit,
            modifier = Modifier.size(width = 48.dp, height = 64.dp),
            interactionSource = submitInteraction,
            shapes = IconButtonDefaults.shapes(shape = submitShape),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = scheme.tertiary,
                contentColor = scheme.onTertiary,
                disabledContainerColor = scheme.surfaceContainer,
                disabledContentColor = scheme.onSurfaceVariant,
            ),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(if (isEditMode) R.drawable.symbol_check else R.drawable.symbol_send),
                contentDescription = submitLabel,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun MemoInputVerticalToolbar(
    currentAccount: Account?,
    currentVisibility: MemoVisibility,
    showSpaceVisibility: Boolean,
    visibilityMenuExpanded: Boolean,
    onVisibilityExpandedChange: (Boolean) -> Unit,
    onVisibilitySelected: (MemoVisibility) -> Unit,
    preview: Boolean,
    onHashTagClick: () -> Unit,
    onPickImage: () -> Unit,
    onPickAttachment: () -> Unit,
    onTakePhoto: () -> Unit,
    onFormat: (MarkdownFormat) -> Unit,
    showLocation: Boolean,
    onLocationClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .padding(vertical = 8.dp)
            .width(44.dp),
        shape = KubusCardShape,
        color = KubusTheme.colors.cardSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(scrollState)
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!preview) MarkdownFormattingButtons(onFormat)
            if (currentAccount !is Account.Local) {
                MemoVisibilityPicker(
                    currentVisibility = currentVisibility,
                    showSpaceVisibility = showSpaceVisibility,
                    expanded = visibilityMenuExpanded,
                    onExpandedChange = onVisibilityExpandedChange,
                    onVisibilitySelected = onVisibilitySelected,
                )
            }
            if (!preview) {
                ActionIconButton(label = stringResource(R.string.tag), onClick = onHashTagClick) {
                    Icon(ImageVector.vectorResource(R.drawable.symbol_tag), contentDescription = null)
                }
            }
            ActionIconButton(label = stringResource(R.string.add_image), onClick = onPickImage) {
                Icon(ImageVector.vectorResource(R.drawable.symbol_image), contentDescription = null)
            }
            ActionIconButton(label = stringResource(R.string.attachment), onClick = onPickAttachment) {
                Icon(ImageVector.vectorResource(R.drawable.symbol_attachment), contentDescription = null)
            }
            ActionIconButton(label = stringResource(R.string.take_photo), onClick = onTakePhoto) {
                Icon(ImageVector.vectorResource(R.drawable.symbol_photo_camera), contentDescription = null)
            }
            if (showLocation) {
                ActionIconButton(label = stringResource(R.string.memo_location), onClick = onLocationClick) {
                    Icon(ImageVector.vectorResource(R.drawable.symbol_location_on), contentDescription = null)
                }
            }
        }
    }
}
