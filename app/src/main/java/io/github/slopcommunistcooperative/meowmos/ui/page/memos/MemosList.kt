package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.net.Uri
import android.content.res.Configuration
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.vectorResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusAlertDialog
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.data.model.MemoEditGesture
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.model.MemoRepresentable
import io.github.slopcommunistcooperative.meowmos.ext.settingsDataStore
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ui.component.ArchivedMemoCard
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusEmptyState
import io.github.slopcommunistcooperative.meowmos.ui.component.WayfindingSectionHeader
import io.github.slopcommunistcooperative.meowmos.ui.component.MemosCard
import io.github.slopcommunistcooperative.meowmos.ui.component.isFamilyMemo
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.util.edgeToEdgeContentPadding
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.util.hasCustomTag
import io.github.slopcommunistcooperative.meowmos.util.memoMatchesSearch
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import io.github.slopcommunistcooperative.meowmos.viewmodel.ManualSyncResult
import io.github.slopcommunistcooperative.meowmos.viewmodel.spaceMemoIdentifier
import timber.log.Timber

internal fun memoFeedColumns(width: Dp, landscape: Boolean): Int =
    if (width < (if (landscape) 480.dp else 600.dp)) 1 else maxOf(2, (width / 300.dp).toInt())

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MemosList(
    contentPadding: PaddingValues,
    feedState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    tag: String? = null,
    searchString: String? = null,
    additionalBottomPadding: Dp = 16.dp,
    onRefresh: (suspend () -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    onMemoClick: ((String, Boolean) -> Unit)? = null,
    archivedResults: List<MemoEntity> = emptyList(),
    showComments: Boolean = false,
    showInitialPlaceholder: Boolean = false,
    refreshEnabled: Boolean = true,
    familyScope: Boolean? = null,
    spaceMemos: List<Memo>? = null,
    selectedSpaceName: String? = null,
    spaceLoadFailed: Boolean = false,
    headerContent: (LazyStaggeredGridScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val navController = LocalRootNavController.current
    val viewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val settings by context.settingsDataStore.data.collectAsStateWithLifecycle(initialValue = Settings())
    val editGesture = settings.usersList
        .firstOrNull { it.accountKey == settings.currentUser }
        ?.settings
        ?.editGesture
    val refreshState = rememberPullToRefreshState()
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var syncAlert by remember { mutableStateOf<PullRefreshSyncAlert?>(null) }
    val accountKey = currentAccount?.accountKey()
    val localMemos by viewModel.memos.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val filteredMemos = remember(localMemos, accountKey, tag, searchString, familyScope, spaceMemos, selectedSpaceName) {
        val accountMemos = localMemos.asSequence().filter { it.accountKey == accountKey }
        val source: Sequence<MemoRepresentable> = if (spaceMemos == null) {
            val (pinned, unpinned) = accountMemos
                .filter { familyScope == null || it.isFamilyMemo() == familyScope }
                .partition { it.pinned }
            (pinned + unpinned).asSequence()
        } else {
            val ownInSpace = accountMemos.filter { it.space == selectedSpaceName }.toList()
            val ownByRemoteId = ownInSpace.filter { it.remoteId != null }.associateBy { it.remoteId }
            val othersInSpace = spaceMemos.filterNot { it.remoteId in ownByRemoteId }
            val combined: List<MemoRepresentable> = (ownInSpace + othersInSpace)
                .sortedWith(compareByDescending<MemoRepresentable> { it.pinned }.thenByDescending { it.date })
            combined.asSequence()
        }
        source.filter { memo ->
            (tag == null || hasCustomTag(memo.content, tag)) &&
                (searchString.isNullOrEmpty() || memoMatchesSearch(memo.content, searchString))
        }.toList()
    }
    var listTopId: String? by rememberSaveable {
        mutableStateOf(null)
    }
    val listContentPadding = edgeToEdgeContentPadding(
        contentPadding,
        additionalBottomPadding
    )
    val loading = showInitialPlaceholder && filteredMemos.isEmpty() &&
        (spaceMemos != null || accountKey == null || localMemos.none { it.accountKey == accountKey })
    val arrival = key(accountKey) {
        rememberMemoFeedReveal(loading, filteredMemos.isNotEmpty())
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            if (!refreshEnabled || isRefreshing) return@PullToRefreshBox
            isRefreshing = true
            scope.launch {
                if (onRefresh != null) {
                    onRefresh()
                } else {
                    when (val result = viewModel.refreshMemos()) {
                        ManualSyncResult.Completed -> Unit
                        is ManualSyncResult.Blocked -> {
                            syncAlert = PullRefreshSyncAlert.Blocked(result.message)
                        }
                        is ManualSyncResult.RequiresConfirmation -> {
                            syncAlert = PullRefreshSyncAlert.RequiresConfirmation(result.version, result.message)
                        }
                        is ManualSyncResult.Failed -> {
                            syncAlert = PullRefreshSyncAlert.Failed(result.message)
                        }
                    }
                }
                isRefreshing = false
            }
        },
        state = refreshState,
        enabled = refreshEnabled,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = refreshState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = contentPadding.calculateTopPadding()),
            )
        },
        modifier = if (showComments) Modifier.fillMaxSize().imePadding() else Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().consumeWindowInsets(contentPadding)) {
            val columns = memoFeedColumns(maxWidth, landscape)
            val mosaic = columns > 1
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                state = feedState,
                contentPadding = listContentPadding,
            ) {
                headerContent?.invoke(this)
                if (loading) {
                    item(key = "loading", span = StaggeredGridItemSpan.FullLine) { MemoFeedPlaceholder() }
                } else if (spaceLoadFailed) {
                    item(key = "space-error", span = StaggeredGridItemSpan.FullLine) {
                        Column(Modifier.padding(horizontal = KubusSpacing.PageInset, vertical = KubusSpacing.Sm)) {
                            Text(stringResource(R.string.kubus_space_load_failed))
                            if (onRefresh != null) TextButton(onClick = { scope.launch { onRefresh() } }) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                } else if (filteredMemos.isEmpty() && archivedResults.isEmpty()) {
                    item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                        KubusEmptyState(
                            icon = ImageVector.vectorResource(R.drawable.symbol_sticky_note_2),
                            title = stringResource(R.string.no_memos),
                            modifier = Modifier.padding(top = KubusSpacing.Sm),
                        )
                    }
                }
                items(filteredMemos, key = { it.feedIdentifier() }) { memo ->
                    val identifier = memo.feedIdentifier()
                    val memoSpace = when (memo) {
                        is MemoEntity -> memo.space
                        is Memo -> memo.space
                        else -> null
                    }
                    val openMemo = {
                        if (onMemoClick != null) {
                            onMemoClick(identifier, mosaic)
                        } else navController.navigate(
                            "${RouteName.MEMO_DETAIL}?memoId=${Uri.encode(identifier)}"
                        )
                    }
                    MemosCard(
                        memo = memo,
                        onClick = openMemo,
                        modifier = Modifier.memoArrival(arrival),
                        editGesture = editGesture ?: MemoEditGesture.NONE,
                        previewMode = true,
                        showSyncStatus = currentAccount !is Account.Local,
                        onTagClick = onTagClick,
                        mosaic = mosaic,
                        footer = if (showComments && currentAccount !is Account.Local && memo.remoteId != null && accountKey != null) {
                            { MemoComments(memo, accountKey, memoSpace, onViewAll = openMemo, previewModifier = Modifier) }
                        } else null,
                    )
                }
                if (archivedResults.isNotEmpty()) {
                    item(key = "archived-header", span = StaggeredGridItemSpan.FullLine) {
                        WayfindingSectionHeader(
                            title = stringResource(R.string.archived),
                        )
                    }
                    items(archivedResults, key = { "archived-${it.identifier}" }) { memo ->
                        ArchivedMemoCard(memo)
                    }
                }
            }
        }
        if (arrival != null) {
            val firstMemoKey = filteredMemos.first().feedIdentifier()
            MemoFeedPlaceholder(
                modifier = Modifier.offset {
                    val layout = feedState.layoutInfo
                    val first = layout.visibleItemsInfo.firstOrNull { it.key == firstMemoKey }
                    IntOffset(0, (first?.offset?.y ?: 0) - layout.viewportStartOffset)
                }
                    .memoPlaceholderExit(arrival) {
                        feedState.firstVisibleItemIndex == 0 && feedState.firstVisibleItemScrollOffset == 0
                    },
                announceLoading = false,
            )
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Timber.d(it)
        }
    }

    LaunchedEffect(filteredMemos.firstOrNull()?.feedIdentifier()) {
        val firstId = filteredMemos.firstOrNull()?.feedIdentifier()
        if (listTopId != null && firstId != null && listTopId != firstId) {
            feedState.scrollToItem(0)
        }
        listTopId = firstId
    }

    when (val alert = syncAlert) {
        null -> Unit
        is PullRefreshSyncAlert.Blocked -> {
            KubusAlertDialog(
                onDismissRequest = { syncAlert = null },
                title = { Text(R.string.unsupported_memos_version_title.string) },
                text = { Text(alert.message) },
                confirmButton = {
                    TextButton(onClick = { syncAlert = null }) {
                        Text(R.string.close.string)
                    }
                }
            )
        }
        is PullRefreshSyncAlert.RequiresConfirmation -> {
            KubusAlertDialog(
                onDismissRequest = { syncAlert = null },
                title = { Text(R.string.unsupported_memos_version_title.string) },
                text = { Text(alert.message) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            syncAlert = null
                            scope.launch {
                                when (val result = viewModel.refreshMemos(alert.version)) {
                                    ManualSyncResult.Completed -> Unit
                                    is ManualSyncResult.Blocked -> {
                                        syncAlert = PullRefreshSyncAlert.Blocked(result.message)
                                    }
                                    is ManualSyncResult.RequiresConfirmation -> {
                                        syncAlert = PullRefreshSyncAlert.RequiresConfirmation(result.version, result.message)
                                    }
                                    is ManualSyncResult.Failed -> {
                                        syncAlert = PullRefreshSyncAlert.Failed(result.message)
                                    }
                                }
                            }
                        }
                    ) {
                        Text(R.string.still_sync.string)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { syncAlert = null }) {
                        Text(R.string.cancel.string)
                    }
                }
            )
        }
        is PullRefreshSyncAlert.Failed -> {
            KubusAlertDialog(
                onDismissRequest = { syncAlert = null },
                title = { Text(R.string.sync_failed.string) },
                text = { Text(alert.message) },
                confirmButton = {
                    TextButton(onClick = { syncAlert = null }) {
                        Text(R.string.close.string)
                    }
                }
            )
        }
    }
}

private fun MemoRepresentable.feedIdentifier(): String =
    if (this is MemoEntity) identifier else spaceMemoIdentifier(requireNotNull(remoteId))

private sealed class PullRefreshSyncAlert {
    data class Blocked(val message: String) : PullRefreshSyncAlert()
    data class RequiresConfirmation(val version: String, val message: String) : PullRefreshSyncAlert()
    data class Failed(val message: String) : PullRefreshSyncAlert()
}
