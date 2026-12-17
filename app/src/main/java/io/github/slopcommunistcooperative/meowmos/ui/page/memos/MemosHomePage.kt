package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusAlertDialog
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.data.model.getOrNull
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.HomeFeedSelection
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusFilterChip
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusPageFilterRail
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusPageTopBar
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSearchButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegment
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegmentTrack
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegments
import io.github.slopcommunistcooperative.meowmos.ui.component.LocalKubusDiscussionActivity
import io.github.slopcommunistcooperative.meowmos.ui.component.isFamilyMemo
import io.github.slopcommunistcooperative.meowmos.ui.component.SyncStatusBadge
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.page.memoinput.MemoSpacePicker
import io.github.slopcommunistcooperative.meowmos.ui.page.common.NewMemoBackgroundKey
import io.github.slopcommunistcooperative.meowmos.ui.page.common.SearchBarBackgroundKey
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackground
import io.github.slopcommunistcooperative.meowmos.ui.util.SharedBackgroundDefaults
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.rememberPressedShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusSpacing
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.util.extractCustomTags
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import io.github.slopcommunistcooperative.meowmos.viewmodel.ManualSyncResult
import kotlinx.coroutines.launch

@Composable
fun MemosHomePage(
    showComposeFab: Boolean = true,
) {
    MemoBrowser(allowSplitPane = false) { onMemoClick ->
        MemosHomePageContent(
            showComposeFab = showComposeFab,
            onMemoClick = onMemoClick,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MemosHomePageContent(
    showComposeFab: Boolean,
    onMemoClick: (String, Boolean) -> Unit,
) {
    val listState = rememberLazyStaggeredGridState()
    val scope = rememberCoroutineScope()
    val rootNavController = LocalRootNavController.current
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val currentUser by userStateViewModel.currentUser.collectAsStateWithLifecycle()
    val syncStatus by memosViewModel.syncStatus.collectAsStateWithLifecycle()
    val initialLoadComplete by memosViewModel.initialLoadComplete.collectAsStateWithLifecycle()
    val initialSyncCompletedFor by memosViewModel.initialSyncCompletedFor.collectAsStateWithLifecycle()
    val localMemos by memosViewModel.memos.collectAsStateWithLifecycle()
    val spacesState by memosViewModel.spacesState.collectAsStateWithLifecycle()
    val homeFeedState by memosViewModel.homeFeedStateFlow.collectAsStateWithLifecycle()
    val rawSpaceTimeline by memosViewModel.spaceTimeline.collectAsStateWithLifecycle()
    val cachedSpaceEntities by memosViewModel.cachedSpaceEntities.collectAsStateWithLifecycle()
    val waitingForFirstMemos = !initialLoadComplete ||
        (currentAccount != null && currentAccount !is Account.Local &&
            initialSyncCompletedFor != currentAccount?.accountKey())

    val snackbar = remember { SnackbarHostState() }
    val retryLabel = stringResource(R.string.retry)
    var syncAlert by remember { mutableStateOf<ManualSyncResult?>(null) }
    var syncSource by remember { mutableStateOf<SyncSource?>(null) }
    val remoteAccount = currentAccount != null && currentAccount !is Account.Local
    val accountKey = currentAccount?.accountKey()
    var selectedTag by rememberSaveable(accountKey) { mutableStateOf<String?>(null) }
    val feedReady = remember(homeFeedState, accountKey) { memosViewModel.isHomeFeedReady(accountKey) }
    val spaces = remember(spacesState, accountKey) { memosViewModel.availableSpaces(accountKey) }
    val resolvedFeed = remember(homeFeedState, spacesState, accountKey, remoteAccount) {
        memosViewModel.resolvedHomeFeed(accountKey, remoteAccount)
    }
    val selectedSpace = if (feedReady) resolvedFeed.selectedSpace else null
    val familyScope = if (feedReady) resolvedFeed.familyScope else false
    val timeline = rawSpaceTimeline?.takeIf {
        it.accountKey == accountKey && it.space == selectedSpace?.name
    }
    val cachedSpaceMemos = if (selectedSpace == null) null else {
        cachedSpaceEntities
            .filter { it.accountKey == accountKey && it.space == selectedSpace.name }
            .map { it.toMemo() }
    }
    val spaceMemos = if (selectedSpace == null) null else {
        cachedSpaceMemos?.ifEmpty { timeline?.response?.getOrNull().orEmpty() }.orEmpty()
    }
    val hasOwnSpaceMemos = selectedSpace != null && localMemos.any {
        it.accountKey == accountKey && it.space == selectedSpace.name
    }
    val spaceLoadFailed = selectedSpace != null &&
        timeline?.response is ApiResult.Failure &&
        spaceMemos.isNullOrEmpty() &&
        !hasOwnSpaceMemos
    val tags = remember(accountKey, remoteAccount, familyScope, spaceMemos, localMemos) {
        val source = spaceMemos?.asSequence() ?: localMemos.asSequence()
            .filter { it.accountKey == accountKey && (!remoteAccount || it.isFamilyMemo() == familyScope) }
        source.flatMap { extractCustomTags(it.content).asSequence() }.toSortedSet().toList()
    }

    LaunchedEffect(accountKey, selectedSpace) {
        if (accountKey != null && selectedSpace != null) {
            memosViewModel.loadSpaceTimeline(accountKey, selectedSpace)
        }
    }

    val activeTag = selectedTag?.takeIf { it in tags }
    val hasFilters = remoteAccount || tags.isNotEmpty()
    val expandedFab by remember(hasFilters, listState) {
        derivedStateOf { listState.firstVisibleItemIndex <= if (hasFilters) 1 else 0 }
    }
    val user = currentUser
    val familyPeople = LocalKubusDiscussionActivity.current?.peopleInLoadedDiscussions(accountKey).orEmpty()
    val shownPeople = if (familyScope) {
        (listOfNotNull(user) + familyPeople).distinctBy { it.identifier }
            .filter { it.name.isNotBlank() }
            .take(if (LocalConfiguration.current.screenWidthDp < 360) 1 else 3)
    } else emptyList()
    val syncInProgress = syncSource != null || syncStatus.syncing

    suspend fun requestManualSync(source: SyncSource, allowHigherV1Version: String? = null) {
        if (syncSource != null || memosViewModel.syncStatus.value.syncing) return
        syncSource = source
        val result = try {
            memosViewModel.refreshMemos(allowHigherV1Version)
        } finally {
            syncSource = null
        }
        when (result) {
            ManualSyncResult.Completed -> Unit
            is ManualSyncResult.Blocked, is ManualSyncResult.RequiresConfirmation -> syncAlert = result
            is ManualSyncResult.Failed -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val action = snackbar.showSnackbar(result.message, retryLabel, duration = SnackbarDuration.Long)
                if (action == SnackbarResult.ActionPerformed) requestManualSync(SyncSource.AppBar, allowHigherV1Version)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            KubusPageTopBar(
                title = R.string.app_name,
                actions = {
                    val scheme = MaterialTheme.colorScheme
                    if (shownPeople.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(KubusSpacing.Xs)) {
                        shownPeople.forEachIndexed { index, person ->
                            val (tile, ink) = when (index) {
                                0 -> scheme.tertiary to scheme.onTertiary
                                1 -> KubusCobalt to androidx.compose.ui.graphics.Color.White
                                else -> scheme.inverseSurface to scheme.inverseOnSurface
                            }
                            Box(
                                Modifier.size(28.dp).background(tile)
                                    .semantics { contentDescription = person.name },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(person.name.take(1).uppercase(), style = MaterialTheme.typography.labelSmall, color = ink)
                            }
                        }
                    }
                    if (remoteAccount && (syncStatus.unsyncedCount > 0 || syncSource == SyncSource.AppBar)) {
                        SyncStatusBadge(
                            syncing = syncInProgress && syncSource != SyncSource.Feed,
                            enabled = !syncInProgress,
                            unsyncedCount = syncStatus.unsyncedCount,
                            onSync = { scope.launch { requestManualSync(SyncSource.AppBar) } },
                        )
                    }
                    KubusSearchButton(
                        backgroundKey = SearchBarBackgroundKey,
                        onClick = { rootNavController.navigate(RouteName.SEARCH) },
                    )
                },
            )
        },
        floatingActionButton = {
            if (showComposeFab) {
                val interactionSource = remember { MutableInteractionSource() }
                val fabShape = rememberPressedShape(interactionSource, KubusPillShape)
                SharedBackground(NewMemoBackgroundKey, fabShape, KubusTheme.colors.wayfindingContainer, spec = SharedBackgroundDefaults.NewMemoSpec) {
                    ExtendedFloatingActionButton(
                        onClick = { rootNavController.navigate(RouteName.INPUT_FROM_FAB) },
                        expanded = expandedFab,
                        shape = fabShape,
                        interactionSource = interactionSource,
                        containerColor = Color.Transparent,
                        contentColor = KubusTheme.colors.onWayfindingContainer,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp,
                            focusedElevation = 0.dp,
                            hoveredElevation = 0.dp,
                        ),
                        text = { Text(stringResource(R.string.new_memo)) },
                        icon = {
                            Icon(
                                ImageVector.vectorResource(R.drawable.symbol_edit),
                                contentDescription = stringResource(R.string.compose),
                            )
                        },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        content = { innerPadding ->
            MemosList(
                onMemoClick = onMemoClick,
                feedState = listState,
                contentPadding = innerPadding,
                tag = activeTag,
                familyScope = if (remoteAccount) familyScope else null,
                additionalBottomPadding = if (showComposeFab) MemoListFabAvoidancePadding else KubusSpacing.Lg,
                onRefresh = {
                    if (accountKey != null && selectedSpace != null) {
                        memosViewModel.loadSpaceTimeline(accountKey, selectedSpace)
                    } else {
                        if (accountKey != null) memosViewModel.refreshSpaces(accountKey)
                        requestManualSync(SyncSource.Feed)
                    }
                },
                refreshEnabled = remoteAccount && !syncInProgress,
                showComments = true,
                showInitialPlaceholder = !feedReady || if (selectedSpace == null) waitingForFirstMemos else (timeline?.response == null && spaceMemos.isNullOrEmpty() && !hasOwnSpaceMemos),
                spaceMemos = spaceMemos,
                selectedSpaceName = selectedSpace?.name,
                spaceLoadFailed = spaceLoadFailed,
                headerContent = {
                    if (hasFilters) item(key = "home:filters", span = StaggeredGridItemSpan.FullLine) {
                        Column {
                            if (spaces.isNotEmpty()) {
                                HomeSpaceTabs(
                                    spaces = spaces,
                                    selectedSpace = selectedSpace,
                                    onSelect = { space ->
                                        if (accountKey != null) {
                                            memosViewModel.selectHomeFeed(
                                                accountKey,
                                                space?.let { HomeFeedSelection.space(it.name) } ?: HomeFeedSelection.Personal,
                                            )
                                        }
                                        selectedTag = null
                                        listState.requestScrollToItem(0)
                                    },
                                    modifier = Modifier.padding(horizontal = KubusSpacing.PageInset).padding(top = KubusSpacing.Sm),
                                )
                            } else if (remoteAccount) {
                                KubusSegments(
                                    labels = listOf(stringResource(R.string.kubus_family_space), stringResource(R.string.kubus_personal)),
                                    selectedIndex = if (familyScope) 0 else 1,
                                    onSelect = { index ->
                                        if (accountKey != null) {
                                            memosViewModel.selectHomeFeed(
                                                accountKey,
                                                if (index == 0) HomeFeedSelection.Family else HomeFeedSelection.Personal,
                                            )
                                        }
                                        selectedTag = null
                                        listState.requestScrollToItem(0)
                                    },
                                    modifier = Modifier.padding(horizontal = KubusSpacing.PageInset).padding(top = KubusSpacing.Sm),
                                )
                            }
                            if (tags.isNotEmpty()) {
                                KubusPageFilterRail {
                                    item {
                                        KubusFilterChip(stringResource(R.string.all_tags), activeTag == null, {
                                            selectedTag = null
                                            scope.launch { listState.scrollToItem(0) }
                                        })
                                    }
                                    items(tags, key = { it }) { tag ->
                                        KubusFilterChip("#$tag", activeTag == tag, {
                                            selectedTag = tag
                                            scope.launch { listState.scrollToItem(0) }
                                        })
                                    }
                                }
                            }
                        }
                    }
                },
                onTagClick = { tag ->
                    if (selectedSpace != null) {
                        selectedTag = tag
                        listState.requestScrollToItem(0)
                    } else {
                        rootNavController.navigate("${RouteName.TAG}/${Uri.encode(tag)}") {
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        },
    )

    when (val alert = syncAlert) {
        null, ManualSyncResult.Completed, is ManualSyncResult.Failed -> Unit
        is ManualSyncResult.Blocked -> {
            KubusAlertDialog(
                onDismissRequest = { syncAlert = null },
                title = { Text(R.string.unsupported_memos_version_title.string) },
                text = { Text(alert.message) },
                confirmButton = {
                    TextButton(onClick = { syncAlert = null }, shapes = ButtonDefaults.shapes()) {
                        Text(R.string.close.string)
                    }
                },
            )
        }
        is ManualSyncResult.RequiresConfirmation -> {
            KubusAlertDialog(
                onDismissRequest = { syncAlert = null },
                title = { Text(R.string.unsupported_memos_version_title.string) },
                text = { Text(alert.message) },
                confirmButton = {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            syncAlert = null
                            scope.launch {
                                requestManualSync(SyncSource.AppBar, allowHigherV1Version = alert.version)
                            }
                        },
                    ) {
                        Text(R.string.still_sync.string)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { syncAlert = null }, shapes = ButtonDefaults.shapes()) {
                        Text(R.string.cancel.string)
                    }
                },
            )
        }
    }
}

@Composable
internal fun HomeSpaceTabs(
    spaces: List<MemoSpace>,
    selectedSpace: MemoSpace?,
    onSelect: (MemoSpace?) -> Unit,
    modifier: Modifier = Modifier,
) {
    KubusSegmentTrack(modifier) {
        MemoSpacePicker(
            spaces, selectedSpace?.name, remembered = null, active = selectedSpace != null,
            modifier = Modifier.weight(1f), onSelect = onSelect,
        )
        KubusSegment(selectedSpace == null, { onSelect(null) }, Modifier.weight(1f)) {
            Text(
                stringResource(R.string.kubus_personal),
                Modifier.padding(horizontal = KubusSpacing.Sm),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val MemoListFabAvoidancePadding = 96.dp

private enum class SyncSource { AppBar, Feed }
