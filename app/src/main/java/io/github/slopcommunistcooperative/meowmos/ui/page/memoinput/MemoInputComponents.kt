package io.github.slopcommunistcooperative.meowmos.ui.page.memoinput

import android.content.ClipData
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.focus.FocusRequester
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusAlertDialog
import io.github.slopcommunistcooperative.meowmos.ui.util.autoFocusKeyboard
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.entity.ResourceEntity
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.MemoLocation
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.ext.icon
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ext.titleResource
import io.github.slopcommunistcooperative.meowmos.ui.component.ActionIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.Attachment
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegment
import io.github.slopcommunistcooperative.meowmos.ui.component.InputImage
import io.github.slopcommunistcooperative.meowmos.ui.component.MemoLocationRow
import io.github.slopcommunistcooperative.meowmos.ui.component.Markdown
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusInsetItemShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.viewmodel.MemoInputViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemoInputTopBar(
    isEditMode: Boolean,
    initialized: Boolean,
    onClose: () -> Unit,
    mode: @Composable () -> Unit,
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

    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(12.dp).background(MaterialTheme.colorScheme.tertiary))
                Text(
                    stringResource(if (isEditMode) R.string.edit else R.string.new_memo),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            KubusIconButton(requestClose, Modifier.padding(start = 12.dp, end = 4.dp)) {
                Icon(ImageVector.vectorResource(R.drawable.symbol_arrow_back), contentDescription = stringResource(R.string.back))
            }
        },
        actions = { Box(Modifier.padding(end = 16.dp)) { mode() } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )
}

@Composable
private fun EditorOptionsMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    aboveAnchor: Boolean = false,
    content: @Composable () -> Unit,
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
            if (aboveAnchor) MenuAnchorPosition.Above else MenuAnchorPosition.Below,
        ),
        properties = if (aboveAnchor) PopupProperties(focusable = false) else MenuDefaults.DefaultMenuProperties,
    ) {
        DropdownMenuGroup(
            shapes = MenuDefaults.groupShapes(shape = KubusCardShape, inactiveShape = KubusCardShape),
            modifier = Modifier.verticalScroll(rememberScrollState()),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            // Material 3 1.5 already insets selectable rows by 4 dp horizontally and 2 dp vertically.
            contentPadding = PaddingValues(horizontal = KubusSpacing.Xs, vertical = KubusSpacing.Sm - 2.dp),
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MemoSpacePicker(
    spaces: List<MemoSpace>,
    selected: String?,
    remembered: MemoSpace?,
    active: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (MemoSpace) -> Unit,
) {
    val onlySpace = spaces.singleOrNull()
    if (onlySpace != null) {
        KubusSegment(selected == onlySpace.name, { onSelect(onlySpace) }, modifier) {
            SpaceTabLabel(onlySpace.title, Modifier.padding(horizontal = KubusSpacing.Sm))
        }
        return
    }

    val canSelect = spaces.isNotEmpty()
    var expanded by remember(canSelect) { mutableStateOf(false) }
    val label = selected?.let { name ->
        spaces.find { it.name == name }?.title
            ?: remembered?.takeIf { it.name == name }?.title
            ?: name.substringAfter('/')
    } ?: stringResource(R.string.kubus_spaces)

    Box(modifier) {
        KubusSegment(active, { expanded = !expanded }, Modifier.fillMaxWidth(), enabled = canSelect) {
            Row(
                Modifier.padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpaceTabLabel(label, Modifier.weight(1f, fill = false))
                Icon(
                    ImageVector.vectorResource(R.drawable.symbol_arrow_drop_down),
                    contentDescription = stringResource(R.string.memo_select_space),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        EditorOptionsMenu(expanded && canSelect, onDismissRequest = { expanded = false }) {
            val shapes = MenuDefaults.itemShapes(shape = KubusInsetItemShape, selectedShape = KubusInsetItemShape)
            spaces.forEach { space ->
                SelectableDropdownMenuItem(
                    selected = space.name == selected,
                    shapes = shapes,
                    text = { Text(space.title) },
                    onClick = {
                        expanded = false
                        onSelect(space)
                    },
                )
            }
        }
    }
}

@Composable
private fun SpaceTabLabel(name: String, modifier: Modifier = Modifier) {
    var clipped by remember(name) { mutableStateOf(false) }
    Text(
        name,
        modifier.then(if (clipped) Modifier.fadeSpaceName() else Modifier),
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { clipped = it.didOverflowWidth },
    )
}

private fun Modifier.fadeSpaceName(): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    val extent = minOf(size.width, 16.dp.toPx())
    val fade = if (layoutDirection == LayoutDirection.Ltr) {
        Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - extent, endX = size.width)
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), endX = extent)
    }
    onDrawWithContent {
        drawContent()
        drawRect(fade, blendMode = BlendMode.DstIn)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MemoVisibilityPicker(
    currentVisibility: MemoVisibility,
    showSpaceVisibility: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onVisibilitySelected: (MemoVisibility) -> Unit,
    enabled: Boolean = true,
    label: String = stringResource(currentVisibility.titleResource),
    showLabel: Boolean = false,
) {
    Box {
        EditorOptionsMenu(
            expanded = expanded && enabled,
            onDismissRequest = { onExpandedChange(false) },
            aboveAnchor = true,
        ) {
            val options = if (showSpaceVisibility) MemoVisibility.entries else NonSpaceVisibilities
            val shapes = MenuDefaults.itemShapes(shape = KubusInsetItemShape, selectedShape = KubusInsetItemShape)
            options.forEach { visibility ->
                SelectableDropdownMenuItem(
                    selected = currentVisibility == visibility,
                    shapes = shapes,
                    text = { Text(stringResource(visibility.titleResource)) },
                    onClick = {
                        onVisibilitySelected(visibility)
                        onExpandedChange(false)
                    },
                    leadingIcon = { Icon(visibility.icon, contentDescription = null) },
                )
            }
        }
        if (showLabel) {
            FilledTonalButton(
                shapes = ButtonDefaults.shapes(),
                enabled = enabled,
                onClick = { onExpandedChange(!expanded) },
                modifier = Modifier.semantics { contentDescription = label },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Icon(currentVisibility.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(
                    stringResource(currentVisibility.titleResource),
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    ImageVector.vectorResource(R.drawable.symbol_arrow_drop_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            FilledTonalIconButton(
                shapes = IconButtonDefaults.shapes(),
                enabled = enabled,
                onClick = { onExpandedChange(!expanded) },
                modifier = Modifier.semantics { contentDescription = label },
            ) {
                Icon(currentVisibility.icon, contentDescription = null)
            }
        }
    }
}

private val NonSpaceVisibilities = MemoVisibility.entries.filterNot { it == MemoVisibility.SPACE }

@Composable
internal fun MarkdownFormattingButtons(
    onFormat: (MarkdownFormat) -> Unit,
    comment: Boolean = false,
) {
    val formats = if (comment) CommentFormats else MemoFormats
    formats.forEach { format ->
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            val interactionSource = remember { MutableInteractionSource() }
            Surface(
                onClick = { onFormat(format) },
                modifier = Modifier.semantics { contentDescription = format.label },
                shape = rememberPressedShape(interactionSource, MaterialTheme.shapes.small,
                    MaterialTheme.shapes.extraSmall.topStart),
                interactionSource = interactionSource,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    when (format) {
                        MarkdownFormat.BOLD -> Icon(ImageVector.vectorResource(R.drawable.symbol_format_bold), null)
                        MarkdownFormat.ITALIC -> Icon(ImageVector.vectorResource(R.drawable.symbol_format_italic), null)
                        MarkdownFormat.CHECKLIST -> Icon(ImageVector.vectorResource(R.drawable.symbol_check_box), null)
                        MarkdownFormat.CODE -> Icon(ImageVector.vectorResource(R.drawable.symbol_code), null)
                        MarkdownFormat.QUOTE -> Icon(ImageVector.vectorResource(R.drawable.symbol_format_quote), null)
                        MarkdownFormat.TABLE -> Icon(ImageVector.vectorResource(R.drawable.symbol_table_chart), null)
                        MarkdownFormat.STRIKETHROUGH -> Icon(ImageVector.vectorResource(R.drawable.symbol_format_strikethrough), null)
                        MarkdownFormat.BULLET -> Icon(ImageVector.vectorResource(R.drawable.symbol_format_list_bulleted), null)
                        MarkdownFormat.NUMBERED -> Icon(ImageVector.vectorResource(R.drawable.symbol_format_list_numbered), null)
                        MarkdownFormat.H1, MarkdownFormat.H2, MarkdownFormat.H3 ->
                            Text(format.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private val CommentFormats = listOf(
    MarkdownFormat.BOLD, MarkdownFormat.ITALIC, MarkdownFormat.CHECKLIST, MarkdownFormat.CODE, MarkdownFormat.QUOTE,
)
private val MemoFormats = listOf(MarkdownFormat.H1, MarkdownFormat.H2) + CommentFormats + listOf(
    MarkdownFormat.TABLE, MarkdownFormat.H3, MarkdownFormat.STRIKETHROUGH, MarkdownFormat.BULLET, MarkdownFormat.NUMBERED,
)

@Composable
internal fun MemoInputBottomBar(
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
    showLocation: Boolean = false,
    onLocationClick: () -> Unit = {},
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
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

@Composable
internal fun MemoEditorTextField(
    modifier: Modifier,
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    label: String,
    enabled: Boolean = true,
    errorMessage: String? = null,
) {
    val panelColor = MaterialTheme.colorScheme.surfaceContainerLow
    TextField(
        modifier = modifier,
        value = text,
        placeholder = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        onValueChange = onTextChange,
        enabled = enabled,
        shape = androidx.compose.ui.graphics.RectangleShape,
        textStyle = MaterialTheme.typography.bodyMedium,
        isError = errorMessage != null,
        supportingText = errorMessage?.let { message -> { Text(message) } },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = panelColor,
            unfocusedContainerColor = panelColor,
            disabledContainerColor = panelColor,
            errorContainerColor = panelColor,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MemoInputEditor(
    modifier: Modifier = Modifier,
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    focusRequester: FocusRequester,
    validMimeTypePrefixes: Set<String>,
    onDroppedText: (String) -> Unit,
    uploadResources: List<ResourceEntity>,
    inputViewModel: MemoInputViewModel,
    location: MemoLocation? = null,
    onLocationClick: () -> Unit = {},
    title: String,
    onTitleChange: (String) -> Unit,
    previewContent: String?,
    host: String,
    taskCount: String?,
    accessoryMaxHeight: Dp,
    autoFocusEnabled: Boolean = true,
    tags: @Composable () -> Unit = {},
) {
    val imageResources = remember(uploadResources) {
        uploadResources.filter { it.mimeType?.startsWith("image/") == true }
    }
    val attachmentResources = remember(uploadResources) {
        uploadResources.filterNot { it.mimeType?.startsWith("image/") == true }
    }

    Column(
        modifier
            .fillMaxHeight()
            .dragAndDropTarget(
                shouldStartDragAndDrop = accept@{ startEvent ->
                    startEvent
                        .mimeTypes()
                        .any { eventMimeType ->
                            validMimeTypePrefixes.any(eventMimeType::startsWith)
                        }
                },
                target = object : DragAndDropTarget {
                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        val androidDragEvent = event.toAndroidDragEvent()
                        val concatText = androidDragEvent.clipData
                            .textList()
                            .fold("") { acc, droppedText ->
                                if (acc.isNotBlank()) {
                                    acc.trimEnd { it == '\n' } + "\n\n" + droppedText.trimStart { it == '\n' }
                                } else {
                                    droppedText
                                }
                            }
                        onDroppedText(concatText)
                        return true
                    }
                }
            )
            .padding(bottom = KubusSpacing.Lg)
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = title,
            onValueChange = onTitleChange,
            placeholder = { Text(stringResource(R.string.kubus_memo_title), style = MaterialTheme.typography.headlineSmall) },
            singleLine = true,
            enabled = previewContent == null,
            trailingIcon = if (taskCount != null) {
                { MemoTaskBadge(taskCount, Modifier.padding(end = 12.dp)) }
            } else null,
            textStyle = MaterialTheme.typography.headlineSmall,
            shape = MaterialTheme.shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )
        if (previewContent == null) {
            val scheme = MaterialTheme.colorScheme
            val inputStyle = MaterialTheme.typography.bodyMedium
            val interaction = remember { MutableInteractionSource() }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.fillMaxWidth().weight(1f).autoFocusKeyboard(
                    enabled = autoFocusEnabled,
                    focusRequester = focusRequester,
                ),
                textStyle = inputStyle.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { field ->
                    TextFieldDefaults.DecorationBox(
                        value = text.text,
                        innerTextField = field,
                        enabled = true,
                        singleLine = false,
                        visualTransformation = VisualTransformation.None,
                        interactionSource = interaction,
                        placeholder = { Text(R.string.any_thoughts.string, style = inputStyle) },
                        contentPadding = PaddingValues(horizontal = KubusSpacing.Lg, vertical = KubusSpacing.Xs),
                        container = {},
                    )
                },
            )
        } else {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(
                    start = KubusSpacing.Lg,
                    top = KubusSpacing.Lg,
                    end = KubusSpacing.Lg,
                    bottom = KubusSpacing.Xs,
                ),
            ) {
                Markdown(previewContent, imageBaseUrl = host)
            }
        }

        if (location != null || uploadResources.isNotEmpty()) {
            Column(
                Modifier.heightIn(max = accessoryMaxHeight).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
            ) {
                location?.let {
                    MemoLocationRow(it, Modifier.padding(horizontal = KubusSpacing.Lg), onClick = onLocationClick)
                }
                if (imageResources.isNotEmpty()) LazyRow(
                    modifier = Modifier.height(72.dp),
                    contentPadding = PaddingValues(horizontal = KubusSpacing.Lg),
                    horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                ) {
                    items(imageResources, key = { it.identifier }) { resource ->
                        InputImage(resource = resource, inputViewModel = inputViewModel)
                    }
                }
                if (attachmentResources.isNotEmpty()) LazyRow(
                    contentPadding = PaddingValues(horizontal = KubusSpacing.Lg),
                    horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                ) {
                    items(attachmentResources, key = { it.identifier }) { resource ->
                        Attachment(
                            resource = resource,
                            onRemove = { inputViewModel.deleteResource(resource.identifier) },
                        )
                    }
                }
            }
        }
        tags()
    }
}

@Composable
private fun MemoTaskBadge(text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text,
        modifier.background(scheme.surfaceContainerLow).padding(horizontal = 8.dp, vertical = 4.dp),
        color = scheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SaveChangesDialog(
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    KubusAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_changes_title)) },
        text = { Text(stringResource(R.string.save_changes_message)) },
        confirmButton = {
            Button(onClick = onSave, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDiscard, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.discard))
            }
        }
    )
}

private fun ClipData.textList(): List<String> {
    return (0 until itemCount)
        .mapNotNull(::getItemAt)
        .mapNotNull { it.text?.toString() }
}
