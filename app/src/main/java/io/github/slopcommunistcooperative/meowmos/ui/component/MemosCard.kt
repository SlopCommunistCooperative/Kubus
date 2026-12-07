package io.github.slopcommunistcooperative.meowmos.ui.component

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skydoves.sandwich.suspendOnSuccess
import kotlinx.coroutines.launch
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.data.model.MemoEditGesture
import io.github.slopcommunistcooperative.meowmos.data.model.MemoRepresentable
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.ext.icon
import io.github.slopcommunistcooperative.meowmos.ext.navigateToMemoEditor
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ext.titleResource
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.util.rememberContainerTransform
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.util.extractCustomTags
import java.util.Locale
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalMemos
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalUserState

internal data class MemoCardTransformKey(val accountKey: String, val identifier: String)

@Composable
fun MemosCard(
    memo: MemoRepresentable,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    editGesture: MemoEditGesture = MemoEditGesture.NONE,
    previewMode: Boolean = false,
    showSyncStatus: Boolean = false,
    onTagClick: ((String) -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val memosViewModel = LocalMemos.current
    val rootNavController = LocalRootNavController.current
    val scope = rememberCoroutineScope()
    val localMemo = memo as? MemoEntity
    val edit = localMemo?.let { editable -> { rootNavController.navigateToMemoEditor(editable.identifier) } }

    val container = localMemo?.let { rememberContainerTransform(MemoCardTransformKey(it.accountKey, it.identifier)) }
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = rememberPressedShape(interactionSource, KubusCardShape)
    val cardModifier = modifier
        .padding(horizontal = KubusSpacing.PageInset, vertical = KubusSpacing.Sm)
        .fillMaxWidth()
        .then(container?.bounds(KubusCardShape) ?: Modifier)
        .clip(cardShape)
        .combinedClickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = if (editGesture == MemoEditGesture.SINGLE && edit != null) edit else onClick,
            onLongClick = edit.takeIf { editGesture == MemoEditGesture.LONG },
            onDoubleClick = edit.takeIf { editGesture == MemoEditGesture.DOUBLE },
        )

    val tags = remember(memo.content) { extractCustomTags(memo.content).take(2).toSet() }
    val user = LocalUserState.current.currentUser
    val author = (memo as? Memo)?.creator?.name
        ?: user?.name?.takeIf { localMemo != null && showSyncStatus && it.isNotBlank() }
    val summary = remember(author, tags) {
        (listOfNotNull(author) + tags.map { "#$it" }).joinToString(" · ")
    }
    val showPendingSync = showSyncStatus && localMemo?.needsSync == true
    val showVisibility = localMemo != null && localMemo.space == null &&
        memo.visibility != (user?.defaultVisibility ?: MemoVisibility.PRIVATE)
    val timestamp = DateUtils.getRelativeTimeSpanString(
        memo.date.toEpochMilli(), System.currentTimeMillis(), DateUtils.SECOND_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()

    Card(
        modifier = cardModifier,
        shape = cardShape,
        colors = kubusCardColors(),
    ) {
        Column(Modifier.padding(top = KubusSpacing.Lg)) {
            if (memo.pinned || summary.isNotEmpty() || showPendingSync || showVisibility) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(
                        start = KubusSpacing.Lg, end = KubusSpacing.Lg, bottom = KubusSpacing.Sm,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Sm),
                    verticalArrangement = Arrangement.spacedBy(KubusSpacing.Xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (memo.pinned) KubusPinnedLabel()
                    if (summary.isNotEmpty()) Text(
                        summary, Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showPendingSync) {
                        Icon(
                            ImageVector.vectorResource(R.drawable.symbol_cloud_off),
                            contentDescription = R.string.memo_sync_pending.string,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (showVisibility) {
                        Icon(
                            memo.visibility.icon,
                            contentDescription = stringResource(memo.visibility.titleResource),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            MemoContent(
                memo,
                previewMode = previewMode,
                displayedTags = tags,
                checkboxChange = localMemo?.let { editable -> { checked, startOffset, endOffset ->
                    scope.launch {
                        var text = memo.content.substring(startOffset, endOffset)
                        text = if (checked) {
                            text.replace("[ ]", "[x]")
                        } else {
                            text.replace("[x]", "[ ]")
                        }
                        memosViewModel.editMemo(
                            editable.identifier,
                            memo.content.replaceRange(startOffset, endOffset, text),
                            editable.resources,
                            memo.visibility
                        )
                    }
                } },
                onViewMore = onClick,
                onTagClick = onTagClick,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    start = KubusSpacing.Lg, end = KubusSpacing.Xs, bottom = KubusSpacing.Xs,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Xs),
            ) {
                KubusMemoTimestamp(timestamp, Modifier.weight(1f))
                footer?.invoke()
                if (localMemo != null) MemosCardActionButton(localMemo)
            }
        }
    }
}

@DrawableRes
internal fun memoPinIcon(pinned: Boolean): Int =
    if (pinned) R.drawable.symbol_keep_off else R.drawable.symbol_push_pin

@Composable
internal fun KubusPinnedLabel() {
    Surface(color = KubusCobalt, contentColor = androidx.compose.ui.graphics.Color.White) {
        Text(
            stringResource(R.string.pinned).uppercase(Locale.ROOT),
            Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
internal fun KubusMemoTimestamp(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
}

@Composable
fun MemosCardActionButton(
    memo: MemoEntity,
    includeEditActions: Boolean = true,
) {
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(ClipboardManager::class.java)
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val rootNavController = LocalRootNavController.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    val memoLabel = stringResource(R.string.memo)

    MemoOverflowMenu(
        onDelete = { showDeleteDialog = true },
        onArchive = { scope.launch { memosViewModel.archiveMemo(memo.identifier) } },
    ) {
        buildList {
            if (includeEditActions) {
                add(
                    MemoMenuAction(
                        if (memo.pinned) R.string.unpin else R.string.pin,
                        memoPinIcon(memo.pinned),
                    ) {
                        scope.launch { memosViewModel.updateMemoPinned(memo.identifier, !memo.pinned) }
                    }
                )
                add(MemoMenuAction(R.string.edit, R.drawable.symbol_edit) {
                    rootNavController.navigateToMemoEditor(memo.identifier)
                })
            }
            add(MemoMenuAction(R.string.share, R.drawable.symbol_share) {
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, memo.content)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, null))
            })
            add(MemoMenuAction(R.string.copy, R.drawable.symbol_content_copy) {
                clipboardManager?.setPrimaryClip(ClipData.newPlainText(memoLabel, memo.content))
            })
            if (currentAccount !is Account.Local) {
                add(MemoMenuAction(R.string.copy_link, R.drawable.symbol_link) {
                    memosViewModel.host.value?.let { host ->
                        val memoUrl = "$host/${memo.remoteId ?: memo.identifier}"
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, memoUrl)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    }
                })
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(R.string.delete_this_memo.string) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            memosViewModel.deleteMemo(memo.identifier).suspendOnSuccess {
                                showDeleteDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(R.string.confirm.string)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {
                    Text(R.string.cancel.string)
                }
            }
        )
    }
}
