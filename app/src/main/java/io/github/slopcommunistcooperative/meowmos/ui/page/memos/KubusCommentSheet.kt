package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skydoves.sandwich.ApiResponse
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.data.model.UserSettings
import io.github.slopcommunistcooperative.meowmos.data.model.commentVisibilityFor
import io.github.slopcommunistcooperative.meowmos.data.service.AccountService
import io.github.slopcommunistcooperative.meowmos.ext.titleResource
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegments
import io.github.slopcommunistcooperative.meowmos.ui.component.LocalKubusDiscussionActivity
import io.github.slopcommunistcooperative.meowmos.ui.component.Markdown
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.MarkdownFormattingButtons
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.MemoEditorTextField
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.MemoVisibilityPicker
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.applyMarkdownFormatToText
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.kubusButtonShapes
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalMemos
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalUserState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KubusCommentSheet(
    accountKey: String,
    parent: String,
    parentVisibility: MemoVisibility,
    parentSpace: String?,
    parentTitle: String,
    edit: Memo? = null,
    parentAuthor: String? = null,
    onClose: () -> Unit,
) {
    val viewModel = LocalMemos.current
    val host = LocalUserState.current.host
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val discussion = LocalKubusDiscussionActivity.current
    val settings by produceState<UserSettings?>(null, accountKey) {
        if (edit == null) value = viewModel.commentSettings(accountKey).first()
    }
    var text by rememberSaveable(edit?.remoteId, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(edit?.content.orEmpty()))
    }
    var selected by rememberSaveable { mutableStateOf<MemoVisibility?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var posting by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val space = parentSpace?.takeIf { it.isNotEmpty() }
    val visibility = selected?.takeUnless { it == MemoVisibility.SPACE && space == null }
        ?: settings?.commentVisibilityFor(parentVisibility, space != null) ?: MemoVisibility.PRIVATE
    val audience = stringResource(visibility.titleResource)
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = { !posting || it != SheetValue.Hidden },
    )
    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.72f
    val scheme = MaterialTheme.colorScheme

    fun perform(delete: Boolean = false) {
        if (posting) return
        posting = true
        failed = false
        scope.launch {
            val succeeded = if (edit == null) {
                viewModel.postMemoComment(accountKey, parent, text.text, visibility, space) is ApiResponse.Success
            } else {
                val repository = EntryPointAccessors.fromApplication(
                    context.applicationContext, CommentAccountEntryPoint::class.java,
                ).accountService().getRemoteRepository()?.takeIf { it.accountKey == accountKey }
                when {
                    repository == null -> false
                    delete -> repository.deleteMemo(edit.remoteId) is ApiResponse.Success
                    else -> repository.updateMemo(edit.remoteId, content = text.text) is ApiResponse.Success
                }
            }
            posting = false
            if (succeeded) {
                if (edit != null) {
                    viewModel.commentPreviews.invalidate(accountKey, parent)
                    discussion?.notifyChange(accountKey, parent)
                }
                onClose()
            } else failed = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!posting) onClose() },
        sheetState = sheetState,
        dragHandle = null,
        shape = RectangleShape,
        containerColor = Color.Transparent,
        contentColor = scheme.onSurface,
        scrimColor = scheme.scrim.copy(alpha = 0.5f),
        tonalElevation = 0.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                .clip(KubusCardShape).background(KubusTheme.colors.cardSurface)
                .heightIn(max = maxHeight).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(12.dp).background(scheme.tertiary))
                Text(
                    stringResource(if (edit == null) R.string.kubus_new_comment else R.string.kubus_edit_comment),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                )
                KubusIconButton(onClose, tonal = true, enabled = !posting) {
                    Icon(ImageVector.vectorResource(R.drawable.symbol_close), stringResource(R.string.close))
                }
            }
            Row(
                Modifier.fillMaxWidth().background(scheme.surfaceContainerLow).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(if (edit == null) R.string.kubus_replying_to_title else R.string.kubus_on_memo_title, parentTitle),
                    Modifier.weight(1f).padding(vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                (edit?.creator?.name ?: parentAuthor)?.takeIf { it.isNotBlank() }?.let {
                    Text(it, Modifier.weight(0.3f, fill = false), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KubusSegments(
                    labels = listOf(stringResource(R.string.kubus_write), stringResource(R.string.kubus_preview)),
                    selectedIndex = if (preview) 1 else 0,
                    onSelect = { preview = it == 1 },
                    compact = true,
                )
                if (edit == null) {
                    MemoVisibilityPicker(
                        currentVisibility = visibility,
                        showSpaceVisibility = space != null,
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        onVisibilitySelected = {
                            selected = it
                            viewModel.rememberCommentVisibility(accountKey, it)
                        },
                        enabled = settings != null && !posting,
                        label = stringResource(R.string.memo_comment_visibility, audience),
                    )
                }
            }
            val error = if (failed) stringResource(
                if (edit == null) R.string.memo_comment_post_failed else R.string.kubus_comment_change_failed,
            ) else null
            if (preview) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 138.dp)
                        .background(scheme.surfaceContainerLow).padding(12.dp),
                ) {
                    Markdown(text.text, imageBaseUrl = host)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } else {
                MemoEditorTextField(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 138.dp, max = 168.dp),
                    text = text,
                    onTextChange = { text = it },
                    label = stringResource(if (edit == null) R.string.kubus_markdown_reply_hint else R.string.memo_comment_write),
                    enabled = !posting,
                    errorMessage = error,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MarkdownFormattingButtons({ if (!posting) text = applyMarkdownFormatToText(text, it) }, comment = true)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { if (edit == null) onClose() else confirmingDelete = true },
                    enabled = !posting,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shapes = kubusButtonShapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = scheme.surfaceContainerLow, contentColor = scheme.onSurface,
                    ),
                ) {
                    if (edit != null) Icon(ImageVector.vectorResource(R.drawable.symbol_delete), null, Modifier.size(16.dp))
                    Text(stringResource(if (edit == null) R.string.cancel else R.string.delete), Modifier.padding(start = if (edit == null) 0.dp else 4.dp))
                }
                Button(
                    onClick = { perform() },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    enabled = !posting && text.text.isNotBlank() && (edit != null || settings != null),
                    shapes = kubusButtonShapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                ) {
                    Icon(ImageVector.vectorResource(if (edit == null) R.drawable.symbol_send else R.drawable.symbol_check), null, Modifier.size(18.dp))
                    Text(stringResource(if (edit == null) R.string.memo_comment_post else R.string.kubus_save_comment), Modifier.padding(start = 8.dp))
                }
            }
            if (confirmingDelete) {
                AlertDialog(
                    onDismissRequest = { confirmingDelete = false },
                    title = { Text(stringResource(R.string.kubus_delete_comment)) },
                    confirmButton = {
                        TextButton(onClick = { confirmingDelete = false; perform(delete = true) }) {
                            Text(stringResource(R.string.delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.cancel)) }
                    },
                )
            }
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface CommentAccountEntryPoint {
    fun accountService(): AccountService
}
