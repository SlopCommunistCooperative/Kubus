package io.github.slopcommunistcooperative.meowmos.ui.page.memos

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusIconButton
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusFilterChip
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusMark
import io.github.slopcommunistcooperative.meowmos.ui.component.KubusSegments
import io.github.slopcommunistcooperative.meowmos.ui.component.LocalKubusDiscussionActivity
import io.github.slopcommunistcooperative.meowmos.ui.component.isFamilyMemo
import io.github.slopcommunistcooperative.meowmos.ui.component.SyncStatusBadge
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalRootNavController
import io.github.slopcommunistcooperative.meowmos.ui.page.common.RouteName
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusPillShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.util.extractCustomTags
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalMemos
import io.github.slopcommunistcooperative.meowmos.viewmodel.LocalUserState
import io.github.slopcommunistcooperative.meowmos.viewmodel.ManualSyncResult
import kotlinx.coroutines.launch

@Composable
fun MemosHomePage(
    showComposeFab: Boolean = true,
    onExplore: (() -> Unit)? = null,
) {
    MemoBrowser { onMemoClick ->
        MemosHomePageContent(
            showComposeFab = showComposeFab,
            onExplore = onExplore,
            onMemoClick = onMemoClick,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MemosHomePageContent(
    showComposeFab: Boolean,
    onExplore: (() -> Unit)?,
    onMemoClick: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val rootNavController = LocalRootNavController.current
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val syncStatus by memosViewModel.syncStatus.collectAsStateWithLifecycle()
    val initialLoadComplete by memosViewModel.initialLoadComplete.collectAsStateWithLifecycle()
    val waitingForFirstMemos = !initialLoadComplete ||
        (currentAccount != null && currentAccount !is Account.Local &&
            (memosViewModel.initialSyncCompletedFor != currentAccount?.accountKey() || syncStatus.syncing))

    val expandedFab by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val retryLabel = stringResource(R.string.retry)
    var syncAlert by remember { mutableStateOf<ManualSyncResult?>(null) }
    var syncSource by remember { mutableStateOf<SyncSource?>(null) }
    val remoteAccount = currentAccount != null && currentAccount !is Account.Local
    val accountKey = currentAccount?.accountKey()
    var family by rememberSaveable(accountKey) { mutableStateOf(true) }
    var selectedTag by rememberSaveable(accountKey) { mutableStateOf<String?>(null) }
    val familyScope = remoteAccount && family
    val tags = remember(memosViewModel, accountKey, remoteAccount, familyScope) {
        derivedStateOf {
            memosViewModel.memos.asSequence()
                .filter { it.accountKey == accountKey && (!remoteAccount || it.isFamilyMemo() == familyScope) }
                .flatMap { extractCustomTags(it.content).asSequence() }
                .toSortedSet()
                .toList()
        }
    }.value
    val activeTag = selectedTag?.takeIf { it in tags }
    val user = userStateViewModel.currentUser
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
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KubusMark()
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                        }
                    },
                    actions = {
                        val scheme = MaterialTheme.colorScheme
                        Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        KubusIconButton(
                            onClick = { rootNavController.navigate(RouteName.SEARCH) },
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.symbol_search), contentDescription = stringResource(R.string.search))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                if (remoteAccount) {
                    KubusSegments(
                        labels = listOf(stringResource(R.string.kubus_family_space), stringResource(R.string.kubus_personal)),
                        selectedIndex = if (familyScope) 0 else 1,
                        onSelect = { index ->
                            family = index == 0
                            selectedTag = null
                            scope.launch { listState.scrollToItem(0) }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp),
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
        },
        floatingActionButton = {
            if (showComposeFab) {
                ExtendedFloatingActionButton(
                    onClick = { rootNavController.navigate(RouteName.INPUT) },
                    expanded = expandedFab,
                    shape = KubusPillShape,
                    containerColor = KubusTheme.colors.wayfindingContainer,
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
        },
        snackbarHost = { SnackbarHost(snackbar) },
        content = { innerPadding ->
            MemosList(
                onMemoClick = onMemoClick,
                lazyListState = listState,
                contentPadding = innerPadding,
                tag = activeTag,
                familyScope = if (remoteAccount) familyScope else null,
                additionalBottomPadding = if (showComposeFab) MemoListFabAvoidancePadding else 20.dp,
                onRefresh = { requestManualSync(SyncSource.Feed) },
                refreshEnabled = remoteAccount && !syncInProgress,
                showComments = true,
                showInitialPlaceholder = waitingForFirstMemos,
                onTagClick = { tag ->
                    rootNavController.navigate("${RouteName.TAG}/${Uri.encode(tag)}") {
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                endContent = onExplore?.let { explore ->
                    { TextButton(onClick = explore, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(stringResource(R.string.explore))
                    } }
                },
            )
        },
    )

    when (val alert = syncAlert) {
        null, ManualSyncResult.Completed, is ManualSyncResult.Failed -> Unit
        is ManualSyncResult.Blocked -> {
            AlertDialog(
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
            AlertDialog(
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

private val MemoListFabAvoidancePadding = 96.dp

private enum class SyncSource { AppBar, Feed }
