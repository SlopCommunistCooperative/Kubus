package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.content.ClipData
import android.content.ClipboardManager
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.data.model.MemoPermissions
import io.github.slopcommunistcooperative.meowmos.data.model.MemoRepresentable
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.ui.component.ActionIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusLowInfoText
import io.github.slopcommunistcooperative.meowmos.ui.component.LocalKubusDiscussionActivity
import io.github.slopcommunistcooperative.meowmos.ui.component.MemoContent
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusInsetItemShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.viewmodel.COMMENT_PREVIEW_SIZE
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import java.util.Locale

private const val THREAD_PAGE_SIZE = 20

private data class CommentPageRequest(val token: String? = null, val retry: Int = 0)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MemoComments(
    memo: MemoRepresentable,
    accountKey: String,
    space: String?,
    onViewAll: (() -> Unit)? = null,
    showNewReply: Boolean = false,
    onCloseNewReply: (() -> Unit)? = null,
    previewModifier: Modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
    modifier: Modifier = Modifier,
) {
    val userState = LocalUserState.current
    val account by userState.currentAccount.collectAsStateWithLifecycle()
    val currentUser by userState.currentUser.collectAsStateWithLifecycle()
    val parent = memo.remoteId ?: return
    if (account == null || account is Account.Local || account?.accountKey() != accountKey) return

    key(accountKey, parent) {
        val viewModel = LocalMemos.current
        val discussion = LocalKubusDiscussionActivity.current
        val refreshMutation = discussion?.revision(accountKey, parent) ?: 0
        val ownId = currentUser?.identifier
        val family = !space.isNullOrBlank() || memo.visibility == MemoVisibility.PROTECTED ||
            memo.visibility == MemoVisibility.SPACE
        val commentRevisions by viewModel.commentRevisions.collectAsStateWithLifecycle()
        val revision = commentRevisions[accountKey to parent] ?: 0
        val preview = onViewAll != null
        val previewGeneration by viewModel.commentPreviews.generation.collectAsStateWithLifecycle()
        val refresh = if (preview) previewGeneration else 0
        val pageSize = if (preview) COMMENT_PREVIEW_SIZE else THREAD_PAGE_SIZE
        var request by remember(revision, refresh, refreshMutation, pageSize) { mutableStateOf(CommentPageRequest()) }
        var response by remember(revision, refresh, refreshMutation, pageSize, request) {
            mutableStateOf<ApiResult<Pair<List<Memo>, String?>>?>(null)
        }
        var comments by remember {
            mutableStateOf(if (preview) viewModel.commentPreviews.peek(accountKey, parent) else emptyList())
        }
        var firstOpenUnread by remember { mutableStateOf<Int?>(null) }
        var replying by rememberSaveable { mutableStateOf(false) }
        var editingId by rememberSaveable { mutableStateOf<String?>(null) }
        LaunchedEffect(revision, refresh, refreshMutation, pageSize, request) {
            val result = if (preview) {
                viewModel.commentPreviews.load(accountKey, parent)
            } else {
                viewModel.listMemoComments(accountKey, parent, pageSize, request.token)
            }
            if (result is ApiResult.Success) {
                comments = if (request.token == null) result.data.first else comments + result.data.first
                if (family) discussion?.observePeople(accountKey, result.data.first)
                if (!preview) {
                    val seen = discussion?.seenThrough(accountKey, parent) ?: Long.MAX_VALUE
                    if (firstOpenUnread == null) firstOpenUnread = result.data.first.count {
                        val creator = it.creator
                        ownId != null && creator != null && creator.identifier != ownId && it.date.toEpochMilliseconds() > seen
                    }
                    discussion?.markSeen(accountKey, parent, result.data.first)
                }
            }
            response = result
        }
        val nextPage = (response as? ApiResult.Success)?.data?.second
        val seen = discussion?.seenThrough(accountKey, parent) ?: Long.MAX_VALUE
        val unread = if (preview && ownId != null) comments.count {
            val creator = it.creator
            creator != null && creator.identifier != ownId && it.date.toEpochMilliseconds() > seen
        } else 0

        Column(modifier.padding(top = if (preview) 0.dp else 16.dp)) {
            if (preview) {
                val scheme = MaterialTheme.colorScheme
                Row(
                    previewModifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val replyLabel = stringResource(R.string.memo_comment_reply)
                    if (comments.isNotEmpty()) {
                        val commentCount = pluralStringResource(R.plurals.kubus_comment_count, comments.size, comments.size)
                        val label = when {
                            unread > 0 -> stringResource(R.string.kubus_unread_count, unread)
                            nextPage != null -> stringResource(R.string.kubus_more_comments, comments.size)
                            else -> commentCount
                        }
                        val interactionSource = remember { MutableInteractionSource() }
                        Surface(
                            modifier = Modifier.combinedClickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                role = Role.Button,
                                onClick = onViewAll,
                                onLongClickLabel = replyLabel,
                                onLongClick = if (memo.archived) null else ({ replying = true }),
                            ),
                            shape = rememberPressedShape(interactionSource, KubusPillShape, MaterialTheme.shapes.small.topStart),
                            color = if (unread > 0) scheme.tertiary else KubusTheme.colors.cardSurface,
                            contentColor = if (unread > 0) scheme.onTertiary else scheme.onSurfaceVariant,
                        ) {
                            Row(
                                Modifier.heightIn(min = 24.dp).padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (unread > 0) Icon(ImageVector.vectorResource(R.drawable.symbol_chat_bubble), null, Modifier.size(14.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    } else if (!memo.archived) {
                        ActionIconButton(replyLabel, { replying = true }) {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_chat_bubble), null, Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                val baseTitle = stringResource(if (family) R.string.kubus_family_comments else R.string.memo_comments).uppercase(Locale.ROOT)
                val headerTitle = if (comments.isNotEmpty()) "$baseTitle · ${comments.size}" else baseTitle
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        headerTitle,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    firstOpenUnread?.takeIf { it > 0 }?.let { count ->
                        Surface(color = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary) {
                            Text(
                                stringResource(R.string.kubus_unread_count, count).uppercase(Locale.ROOT),
                                Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
            if (!preview) {
                if (comments.isNotEmpty()) {
                    val scheme = MaterialTheme.colorScheme
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = KubusCardShape,
                        color = KubusTheme.colors.cardSurface,
                    ) {
                        Column {
                            comments.forEachIndexed { index, comment ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = scheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                key(comment.remoteId) {
                                    CommentBody(
                                        comment,
                                        onEdit = if (MemoPermissions.canEditComment(comment, memo.archived, currentUser, account)) {
                                            { editingId = comment.remoteId }
                                        } else null,
                                    )
                                }
                            }
                        }
                    }
                }
                when {
                    response == null -> Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LoadingIndicator(modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodySmall)
                    }
                    response is ApiResult.Failure -> Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.memo_comment_load_failed), Modifier.weight(1f))
                        TextButton(
                            onClick = { request = request.copy(retry = request.retry + 1) },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                    nextPage != null -> TextButton(
                        onClick = { request = CommentPageRequest(nextPage) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) { Text(stringResource(R.string.view_more)) }
                }
            }
        }
        if (!memo.archived && (replying || showNewReply || editingId != null)) {
            val parentTitle = memo.content.lineSequence().firstOrNull { it.isNotBlank() }
                ?.trim()?.removePrefix("# ") ?: stringResource(R.string.memo)
            if (replying || showNewReply) {
                val parentAuthor = (memo as? Memo)?.creator?.name ?: currentUser?.name
                KubusCommentSheet(accountKey, parent, memo.visibility, space, parentTitle, parentAuthor = parentAuthor, onClose = {
                    replying = false
                    onCloseNewReply?.invoke()
                })
            }
            val editedComment = editingId?.let { id -> comments.firstOrNull { it.remoteId == id } }
            if (editedComment != null && MemoPermissions.canEditComment(editedComment, memo.archived, currentUser, account)) {
                KubusCommentSheet(
                    accountKey, parent, memo.visibility, space, parentTitle,
                    edit = editedComment,
                    onClose = { editingId = null },
                )
            }
        }
    }
}


@Composable
private fun CommentBody(comment: Memo, onEdit: (() -> Unit)?) {
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(ClipboardManager::class.java)
    val commentLabel = stringResource(R.string.memo_comments)
    val author = comment.creator?.name?.takeIf { it.isNotBlank() }
    val time = DateUtils.getRelativeTimeSpanString(
        comment.date.toEpochMilliseconds(), System.currentTimeMillis(), DateUtils.SECOND_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
    val authorAccent = ((comment.creator?.identifier?.hashCode() ?: 0) and 1) == 0
    val scheme = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = { menuExpanded = true },
            ),
    ) {
        Row(
            Modifier
                .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 2.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (author != null) {
                Box(
                    Modifier
                        .size(20.dp)
                        .background(if (authorAccent) KubusCobalt else scheme.inverseSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        author.take(1).uppercase(),
                        color = if (authorAccent) androidx.compose.ui.graphics.Color.White else scheme.inverseOnSurface,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Text(
                    author,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Box(Modifier.weight(1f))
            }
            Box {
                ActionIconButton(stringResource(R.string.more_options), { menuExpanded = true }) {
                    Icon(
                        ImageVector.vectorResource(R.drawable.symbol_more_vert),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = scheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = KubusCardShape,
                    containerColor = KubusTheme.colors.menuSurface,
                    shadowElevation = 0.dp,
                ) {
                    val itemPadding = Modifier.padding(horizontal = KubusSpacing.Xs)
                    val labelPadding = Modifier.padding(start = KubusSpacing.Sm)
                    if (onEdit != null) {
                        DropdownMenuItem(
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                            text = { Text(stringResource(R.string.kubus_edit_comment), modifier = labelPadding) },
                            shape = KubusInsetItemShape,
                            modifier = itemPadding,
                            leadingIcon = {
                                Icon(ImageVector.vectorResource(R.drawable.symbol_edit), contentDescription = null)
                            },
                        )
                    }
                    DropdownMenuItem(
                        onClick = {
                            menuExpanded = false
                            clipboardManager?.setPrimaryClip(ClipData.newPlainText(commentLabel, comment.content))
                        },
                        text = { Text(stringResource(R.string.copy), modifier = labelPadding) },
                        shape = KubusInsetItemShape,
                        modifier = itemPadding,
                        leadingIcon = {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_content_copy), contentDescription = null)
                        },
                    )
                }
            }
        }
        MemoContent(comment, selectable = true)
        // Lv3: comment timestamp at bottom of content, no background fill, lower contrast
        KubusLowInfoText(
            text = time,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        )
    }
}
