package io.github.slopcommunistcooperative.meowmos.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skydoves.sandwich.ApiResponse
import com.skydoves.sandwich.getOrNull
import com.skydoves.sandwich.suspendOnSuccess
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.slopcommunistcooperative.meowmos.data.constant.MemosVersionSupport
import io.github.slopcommunistcooperative.meowmos.data.constant.KubusException
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.local.entity.ResourceEntity
import io.github.slopcommunistcooperative.meowmos.data.local.entity.SpaceMemoEntity
import io.github.slopcommunistcooperative.meowmos.data.model.DailyUsageStat
import io.github.slopcommunistcooperative.meowmos.data.model.HomeFeedSelection
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.data.model.MemoLocationChange
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.data.model.ResolvedHomeFeed
import io.github.slopcommunistcooperative.meowmos.data.model.Resource
import io.github.slopcommunistcooperative.meowmos.data.model.SyncStatus
import io.github.slopcommunistcooperative.meowmos.data.model.UserSettings
import io.github.slopcommunistcooperative.meowmos.data.model.resolveHomeFeed
import io.github.slopcommunistcooperative.meowmos.data.repository.MemosV1Repository
import io.github.slopcommunistcooperative.meowmos.data.repository.RemoteRepository
import io.github.slopcommunistcooperative.meowmos.data.repository.SyncingRepository
import io.github.slopcommunistcooperative.meowmos.data.service.AccountService
import io.github.slopcommunistcooperative.meowmos.data.service.MemoService
import io.github.slopcommunistcooperative.meowmos.data.service.MemoSpaceCache
import io.github.slopcommunistcooperative.meowmos.ext.getErrorMessage
import io.github.slopcommunistcooperative.meowmos.ext.settingsDataStore
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ext.updateUserSettings
import io.github.slopcommunistcooperative.meowmos.widget.WidgetUpdater
import io.github.slopcommunistcooperative.meowmos.util.extractCustomTags
import timber.log.Timber
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

internal data class SpaceTimeline(
    val accountKey: String,
    val space: String,
    val response: ApiResponse<List<Memo>>? = null,
)

internal data class PendingConflictDraft(
    val identifier: String,
    val content: String,
    val visibility: MemoVisibility,
    val pinned: Boolean,
)

internal fun spaceMemoIdentifier(remoteId: String): String = "space:$remoteId"
internal fun isSpaceMemoIdentifier(identifier: String?): Boolean = identifier?.startsWith("space:") == true
internal fun remoteIdFromSpaceMemoIdentifier(identifier: String): String = identifier.removePrefix("space:")

@HiltViewModel
class MemosViewModel @Inject constructor(
    private val memoService: MemoService,
    private val accountService: AccountService,
    @param:ApplicationContext private val appContext: Context
) : ViewModel() {

    var memos = mutableStateListOf<MemoEntity>()
        private set
    val tags: List<String> by derivedStateOf {
        memos.asSequence()
            .flatMap { extractCustomTags(it.content).asSequence() }
            .filter { it.isNotBlank() }
            .toSortedSet()
            .toList()
    }
    var errorMessage: String? by mutableStateOf(null)
        private set
    var matrix by mutableStateOf(DailyUsageStat.initialMatrix)
        private set

    val host: StateFlow<String?> =
        accountService.currentAccount
            .map { it?.getAccountInfo()?.host }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val syncStatus: StateFlow<SyncStatus> =
        memoService.syncStatus.stateIn(viewModelScope, SharingStarted.Eagerly, SyncStatus())

    private val initialLoad = MutableStateFlow(false)
    internal val initialLoadComplete = initialLoad.asStateFlow()
    internal var initialSyncCompletedFor: String? by mutableStateOf(null)
        private set
    private val commentRevisions = mutableStateMapOf<Pair<String, String>, Int>()
    internal val commentPreviews = CommentPreviewCache { accountKey, parent ->
        listMemoComments(accountKey, parent, COMMENT_PREVIEW_SIZE, null)
    }
    private data class AccountFeedState(
        val accountKey: String,
        val selection: HomeFeedSelection?,
        val lastMemoSpace: MemoSpace?,
        val spacesConfirmedFromServer: Boolean = false,
    )

    private var spaces by mutableStateOf<Pair<String, List<MemoSpace>>?>(null)
    private var homeFeedState by mutableStateOf<AccountFeedState?>(null)
    private val spaceCache = MemoSpaceCache(appContext.settingsDataStore) { accountKey ->
        (commentRepository(accountKey) as? MemosV1Repository)?.listSpaces()?.getOrNull()
    }
    internal var spaceTimeline by mutableStateOf<SpaceTimeline?>(null, referentialEqualityPolicy())
        private set
    private val selectedSpaceFlow = MutableStateFlow<Pair<String, String>?>(null)
    internal var cachedSpaceEntities by mutableStateOf<List<SpaceMemoEntity>>(emptyList())
        private set
    internal var pendingConflictDraft by mutableStateOf<PendingConflictDraft?>(null)
        private set

    internal fun setPendingConflictDraft(draft: PendingConflictDraft?) {
        pendingConflictDraft = draft
    }

    internal fun consumePendingConflictDraft(identifier: String): PendingConflictDraft? {
        val draft = pendingConflictDraft?.takeIf { it.identifier == identifier } ?: return null
        pendingConflictDraft = null
        return draft
    }

    internal fun spaceMemoEntity(accountKey: String?, remoteId: String?): SpaceMemoEntity? {
        if (accountKey == null || remoteId == null) return null
        return cachedSpaceEntities.firstOrNull { it.accountKey == accountKey && it.remoteId == remoteId }
    }

    internal suspend fun loadSpaceMemoEntity(identifier: String): SpaceMemoEntity? = withContext(viewModelScope.coroutineContext) {
        if (!isSpaceMemoIdentifier(identifier)) return@withContext null
        val remoteId = remoteIdFromSpaceMemoIdentifier(identifier)
        (memoService.getRepository() as? SyncingRepository)?.getSpaceMemo(remoteId)
    }

    internal fun isHomeFeedReady(accountKey: String?): Boolean =
        accountKey == null || homeFeedState?.accountKey == accountKey

    internal fun resolvedHomeFeed(accountKey: String?, remoteAccount: Boolean): ResolvedHomeFeed {
        val state = homeFeedState?.takeIf { it.accountKey == accountKey }
        return resolveHomeFeed(
            remoteAccount = remoteAccount,
            availableSpaces = availableSpaces(accountKey),
            selection = state?.selection,
            lastMemoSpace = state?.lastMemoSpace,
            spacesConfirmedFromServer = state?.spacesConfirmedFromServer == true,
        )
    }

    internal fun selectHomeFeed(accountKey: String, selection: HomeFeedSelection) {
        val current = homeFeedState?.takeIf { it.accountKey == accountKey }
        homeFeedState = current?.copy(selection = selection)
            ?: AccountFeedState(accountKey = accountKey, selection = selection, lastMemoSpace = null)
        viewModelScope.launch {
            try {
                appContext.updateUserSettings(accountKey) { it.copy(lastHomeFeed = selection) }
            } catch (error: IOException) {
                Timber.w(error, "Could not persist home feed selection")
            }
        }
    }

    internal fun availableSpaces(accountKey: String?): List<MemoSpace> =
        spaces?.takeIf { it.first == accountKey }?.second.orEmpty()

    fun spaceTitle(spaceName: String?): String? =
        spaces?.second?.firstOrNull { it.name == spaceName }?.title?.takeIf { it.isNotBlank() }

    internal suspend fun spacesForEditor(accountKey: String): List<MemoSpace>? =
        spaces?.takeIf { it.first == accountKey }?.second ?: spaceCache.forEditor(accountKey)

    internal suspend fun refreshSpaces(accountKey: String) {
        val available = spaceCache.refresh(accountKey) ?: return
        coroutineContext.ensureActive()
        if (accountService.currentAccount.first()?.accountKey() == accountKey) {
            spaces = accountKey to available
            val current = homeFeedState?.takeIf { it.accountKey == accountKey }
            if (current != null) {
                val updated = current.copy(spacesConfirmedFromServer = true)
                val resolved = resolveHomeFeed(
                    remoteAccount = true,
                    availableSpaces = available,
                    selection = updated.selection,
                    lastMemoSpace = updated.lastMemoSpace,
                    spacesConfirmedFromServer = true,
                )
                if (resolved.staleSpaceConfirmedRemoved) {
                    val fallback = resolved.selectedSpace?.let { HomeFeedSelection.space(it.name) }
                        ?: HomeFeedSelection.Personal
                    homeFeedState = updated.copy(selection = fallback)
                    try {
                        appContext.updateUserSettings(accountKey) { it.copy(lastHomeFeed = fallback) }
                    } catch (error: IOException) {
                        Timber.w(error, "Could not update stale home feed selection")
                    }
                } else {
                    homeFeedState = updated
                }
            }
        }
    }

    internal suspend fun loadSpaceTimeline(accountKey: String, space: MemoSpace) {
        selectedSpaceFlow.value = accountKey to space.name
        val previous = spaceTimeline?.takeIf { it.accountKey == accountKey && it.space == space.name }
        val request = SpaceTimeline(accountKey, space.name, previous?.response?.takeIf { it is ApiResponse.Success })
        spaceTimeline = request
        val syncingRepo = memoService.getRepository() as? SyncingRepository
        val response: ApiResponse<List<Memo>> = if (syncingRepo != null) {
            when (val synced = syncingRepo.syncSpace(space)) {
                is ApiResponse.Success -> ApiResponse.Success(
                    cachedSpaceEntities.filter { it.accountKey == accountKey && it.space == space.name }.map { it.toMemo() }
                )
                is ApiResponse.Failure.Error -> synced
                is ApiResponse.Failure.Exception -> synced
            }
        } else {
            val repository = commentRepository(accountKey) as? MemosV1Repository
            repository?.listSpaceMemos(space)
                ?: ApiResponse.Failure.Exception(KubusException.notLogin)
        }
        coroutineContext.ensureActive()
        if (spaceTimeline === request) {
            spaceTimeline = request.copy(response = response)
        }
    }

    internal fun findSpaceMemo(accountKey: String?, identifier: String): Memo? {
        if (accountKey == null || !isSpaceMemoIdentifier(identifier)) return null
        val remoteId = remoteIdFromSpaceMemoIdentifier(identifier)
        cachedSpaceEntities.firstOrNull { it.accountKey == accountKey && it.remoteId == remoteId }
            ?.let { return it.toMemo() }
        return spaceTimeline?.takeIf { it.accountKey == accountKey }?.response?.getOrNull()
            ?.firstOrNull { spaceMemoIdentifier(it.remoteId) == identifier }
    }

    internal suspend fun updateSpaceMemo(
        remoteId: String,
        content: String? = null,
        visibility: MemoVisibility? = null,
        pinned: Boolean? = null,
        archived: Boolean? = null,
        location: MemoLocationChange? = null,
        space: String? = null,
        resources: List<Resource>? = null,
    ): ApiResponse<SpaceMemoEntity> = withContext(viewModelScope.coroutineContext) {
        val repo = memoService.getRepository() as? SyncingRepository
            ?: return@withContext ApiResponse.Failure.Exception(KubusException.notLogin)
        repo.updateSpaceMemo(
            remoteId = remoteId,
            content = content,
            visibility = visibility,
            pinned = pinned,
            archived = archived,
            location = location,
            space = space,
            resources = resources,
        )
    }

    internal suspend fun updateSpaceMemoPinned(remoteId: String, pinned: Boolean): ApiResponse<SpaceMemoEntity> =
        updateSpaceMemo(remoteId = remoteId, pinned = pinned)

    internal suspend fun archiveSpaceMemo(remoteId: String): ApiResponse<SpaceMemoEntity> =
        updateSpaceMemo(remoteId = remoteId, archived = true)

    internal suspend fun deleteSpaceMemo(remoteId: String): ApiResponse<Unit> = withContext(viewModelScope.coroutineContext) {
        val repo = memoService.getRepository() as? SyncingRepository
            ?: return@withContext ApiResponse.Failure.Exception(KubusException.notLogin)
        repo.deleteSpaceMemo(remoteId)
    }

    internal suspend fun resolveSpaceMemoConflict(
        remoteId: String,
        resolvedContent: String,
        visibility: MemoVisibility? = null,
        pinned: Boolean? = null,
    ): ApiResponse<SpaceMemoEntity> = withContext(viewModelScope.coroutineContext) {
        val repo = memoService.getRepository() as? SyncingRepository
            ?: return@withContext ApiResponse.Failure.Exception(KubusException.notLogin)
        repo.resolveSpaceMemoConflict(remoteId, resolvedContent, visibility, pinned)
    }

    internal suspend fun updateMemoComment(
        accountKey: String,
        parent: String,
        commentRemoteId: String,
        content: String,
    ): ApiResponse<Memo> = withContext(viewModelScope.coroutineContext) {
        val repository = commentRepository(accountKey)
            ?: return@withContext ApiResponse.Failure.Exception(KubusException.notLogin)
        repository.updateMemo(commentRemoteId, content = content).suspendOnSuccess {
            commentPreviews.invalidate(accountKey, parent)
            commentRevisions[accountKey to parent] = commentRevision(accountKey, parent) + 1
        }
    }

    internal suspend fun deleteMemoComment(
        accountKey: String,
        parent: String,
        commentRemoteId: String,
    ): ApiResponse<Unit> = withContext(viewModelScope.coroutineContext) {
        val repository = commentRepository(accountKey)
            ?: return@withContext ApiResponse.Failure.Exception(KubusException.notLogin)
        repository.deleteMemo(commentRemoteId).suspendOnSuccess {
            commentPreviews.invalidate(accountKey, parent)
            commentRevisions[accountKey to parent] = commentRevision(accountKey, parent) + 1
        }
    }

    internal fun commentRevision(accountKey: String, parent: String): Int =
        commentRevisions[accountKey to parent] ?: 0

    internal fun commentSettings(accountKey: String) = appContext.settingsDataStore.data
        .map { settings -> settings.usersList.firstOrNull { it.accountKey == accountKey }?.settings ?: UserSettings() }
        .distinctUntilChanged()

    internal fun rememberCommentVisibility(accountKey: String, visibility: MemoVisibility) {
        viewModelScope.launch {
            try {
                appContext.updateUserSettings(accountKey) { it.copy(lastCommentVisibility = visibility) }
            } catch (error: IOException) {
                Timber.w(error, "Could not remember comment visibility")
            }
        }
    }

    internal suspend fun listMemoComments(
        accountKey: String,
        parent: String,
        pageSize: Int,
        pageToken: String?,
    ): ApiResponse<Pair<List<Memo>, String?>> {
        val repository = commentRepository(accountKey)
            ?: return ApiResponse.Failure.Exception(KubusException.notLogin)
        return repository.listComments(parent, pageSize, pageToken)
    }

    internal suspend fun postMemoComment(
        accountKey: String,
        parent: String,
        content: String,
        visibility: MemoVisibility,
        space: String?,
    ): ApiResponse<Memo> = withContext(viewModelScope.coroutineContext) {
        val repository = commentRepository(accountKey)
            ?: return@withContext ApiResponse.Failure.Exception(KubusException.notLogin)
        repository.createComment(parent, content, visibility, space).suspendOnSuccess {
            commentPreviews.invalidate(accountKey, parent)
            commentRevisions[accountKey to parent] = commentRevision(accountKey, parent) + 1
        }
    }

    private suspend fun commentRepository(accountKey: String): RemoteRepository? =
        accountService.getRemoteRepository()?.takeIf { it.accountKey == accountKey }

    init {
        snapshotFlow { memos.toList() }
            .onEach { matrix = calculateMatrix() }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            try {
                loadMemosSnapshot()
            } finally {
                initialLoad.value = true
            }

            memoService.syncStatus
                .map { it.syncing }
                .distinctUntilChanged()
                .collectLatest { syncing ->
                    if (syncing) {
                        return@collectLatest
                    }
                    memoService.memos.collectLatest { latestMemos ->
                        applyMemos(latestMemos)
                    }
                }
        }

        viewModelScope.launch {
            accountService.currentAccount
                .map { it?.accountKey() }
                .distinctUntilChanged()
                .collectLatest { accountKey ->
                    commentPreviews.clear()
                    spaces = null
                    homeFeedState = null
                    spaceTimeline = null
                    selectedSpaceFlow.value = null
                    cachedSpaceEntities = emptyList()
                    pendingConflictDraft = null
                    if (accountKey != null) {
                        val userSettings = appContext.settingsDataStore.data.first()
                            .usersList.firstOrNull { it.accountKey == accountKey }?.settings
                        spaces = userSettings?.cachedMemoSpaces?.let { accountKey to it }
                        homeFeedState = AccountFeedState(
                            accountKey = accountKey,
                            selection = userSettings?.lastHomeFeed,
                            lastMemoSpace = userSettings?.lastMemoSpace,
                            spacesConfirmedFromServer = false,
                        )
                        refreshSpaces(accountKey)
                    }
                }
        }

        viewModelScope.launch {
            selectedSpaceFlow.collectLatest { selection ->
                if (selection == null) {
                    cachedSpaceEntities = emptyList()
                    return@collectLatest
                }
                val (accountKey, spaceName) = selection
                val repo = memoService.getRepository() as? SyncingRepository
                if (repo == null) {
                    cachedSpaceEntities = emptyList()
                    return@collectLatest
                }
                repo.observeSpaceMemos(spaceName).collectLatest { entities ->
                    if (selectedSpaceFlow.value == accountKey to spaceName) {
                        cachedSpaceEntities = entities
                    }
                }
            }
        }

        viewModelScope.launch {
            accountService.currentAccount
                .map { it?.accountKey() }
                .distinctUntilChanged()
                .collectLatest { accountKey ->
                    initialSyncCompletedFor = null
                    if (accountKey != null) {
                        try {
                            syncMemosAutomatically()
                        } finally {
                            initialSyncCompletedFor = accountKey
                        }
                    }
                }
        }
    }

    private suspend fun loadMemosSnapshot() {
        when (val response = memoService.getRepository().listMemos()) {
            is ApiResponse.Success -> {
                applyMemos(response.data)
            }
            else -> {
                errorMessage = response.getErrorMessage()
            }
        }
    }

    suspend fun refreshLocalSnapshot() = withContext(viewModelScope.coroutineContext) {
        loadMemosSnapshot()
    }

    suspend fun awaitInitialLoad() {
        initialLoad.first { it }
    }

    private fun applyMemos(latestMemos: List<MemoEntity>) {
        memos.clear()
        memos.addAll(latestMemos)
        errorMessage = null
    }

    suspend fun loadMemos(syncAfterLoad: Boolean = true) = withContext(viewModelScope.coroutineContext) {
        if (syncAfterLoad) syncMemosAutomatically()
    }

    private suspend fun syncMemosAutomatically() {
        val compatibility = accountService.checkCurrentAccountSyncCompatibility(isAutomatic = true)
        if (compatibility !is AccountService.SyncCompatibility.Allowed) return

        val syncResult = memoService.sync(false)
        if (syncResult is ApiResponse.Success) {
            WidgetUpdater.updateWidgets(appContext)
        } else if (!syncResult.isAccessTokenInvalidFailure()) {
            errorMessage = syncResult.getErrorMessage()
        }
    }

    suspend fun refreshMemos(allowHigherV1Version: String? = null): ManualSyncResult = withContext(viewModelScope.coroutineContext) {
        when (val compatibility = accountService.checkCurrentAccountSyncCompatibility(
            isAutomatic = false,
            allowHigherV1Version = allowHigherV1Version
        )) {
            is AccountService.SyncCompatibility.Blocked -> {
                return@withContext ManualSyncResult.Blocked(
                    compatibility.message ?: MemosVersionSupport.supportedVersionsMessage(appContext)
                )
            }
            is AccountService.SyncCompatibility.RequiresConfirmation -> {
                return@withContext ManualSyncResult.RequiresConfirmation(
                    version = compatibility.version,
                    message = compatibility.message
                )
            }
            AccountService.SyncCompatibility.Allowed -> Unit
        }

        val syncResult = memoService.sync(true)
        if (syncResult is ApiResponse.Success) {
            if (allowHigherV1Version != null) {
                accountService.rememberAcceptedUnsupportedSyncVersion(allowHigherV1Version)
            }
            commentPreviews.clear()
            WidgetUpdater.updateWidgets(appContext)
        } else {
            val message = syncResult.getErrorMessage()
            errorMessage = message
            return@withContext ManualSyncResult.Failed(message)
        }
        ManualSyncResult.Completed
    }

    private fun ApiResponse<Unit>.isAccessTokenInvalidFailure(): Boolean {
        return this is ApiResponse.Failure.Exception && this.throwable == KubusException.accessTokenInvalid
    }

    suspend fun updateMemoPinned(memoIdentifier: String, pinned: Boolean) = withContext(viewModelScope.coroutineContext) {
        memoService.getRepository().updateMemo(memoIdentifier, pinned = pinned).suspendOnSuccess {
            updateMemo(data)
            // Update widgets after pinning/unpinning a memo
            WidgetUpdater.updateWidgets(appContext)
        }
    }

    suspend fun editMemo(memoIdentifier: String, content: String, resourceList: List<ResourceEntity>?, visibility: MemoVisibility): ApiResponse<MemoEntity> = withContext(viewModelScope.coroutineContext) {
        memoService.getRepository().updateMemo(memoIdentifier, content, resourceList, visibility).suspendOnSuccess {
            updateMemo(data)
            // Update widgets after editing a memo
            WidgetUpdater.updateWidgets(appContext)
        }
    }

    suspend fun archiveMemo(memoIdentifier: String) = withContext(viewModelScope.coroutineContext) {
        memoService.getRepository().archiveMemo(memoIdentifier).suspendOnSuccess {
            memos.removeIf { it.identifier == memoIdentifier }
            // Update widgets after archiving a memo
            WidgetUpdater.updateWidgets(appContext)
        }
    }

    suspend fun deleteMemo(memoIdentifier: String) = withContext(viewModelScope.coroutineContext) {
        memoService.getRepository().deleteMemo(memoIdentifier).suspendOnSuccess {
            memos.removeIf { it.identifier == memoIdentifier }
            // Update widgets after deleting a memo
            WidgetUpdater.updateWidgets(appContext)
        }
    }

    suspend fun cacheResourceFile(resourceIdentifier: String, downloadedUri: Uri): ApiResponse<Unit> = withContext(viewModelScope.coroutineContext) {
        memoService.getRepository().cacheResourceFile(resourceIdentifier, downloadedUri)
    }

    suspend fun getResourceById(resourceIdentifier: String): ResourceEntity? = withContext(viewModelScope.coroutineContext) {
        when (val response = memoService.getRepository().listResources()) {
            is ApiResponse.Success -> response.data.firstOrNull { it.identifier == resourceIdentifier }
            else -> null
        }
    }

    private fun updateMemo(memo: MemoEntity) {
        val index = memos.indexOfFirst { it.identifier == memo.identifier }
        if (index != -1) {
            memos[index] = memo
        }
    }

    private fun calculateMatrix(): List<DailyUsageStat> {
        val countMap = HashMap<LocalDate, Int>()

        for (memo in memos) {
            val date = memo.date.atZone(OffsetDateTime.now().offset).toLocalDate()
            countMap[date] = (countMap[date] ?: 0) + 1
        }

        return DailyUsageStat.initialMatrix.map {
            it.copy(count = countMap[it.date] ?: 0)
        }
    }
}

val LocalMemos =
    compositionLocalOf<MemosViewModel> { error(io.github.slopcommunistcooperative.meowmos.R.string.memos_view_model_not_found.string) }

sealed class ManualSyncResult {
    object Completed : ManualSyncResult()
    data class Blocked(val message: String) : ManualSyncResult()
    data class RequiresConfirmation(val version: String, val message: String) : ManualSyncResult()
    data class Failed(val message: String) : ManualSyncResult()
}
