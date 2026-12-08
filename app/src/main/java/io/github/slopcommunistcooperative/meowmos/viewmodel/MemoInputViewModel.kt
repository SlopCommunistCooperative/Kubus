package io.github.slopcommunistcooperative.meowmos.viewmodel

import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.local.entity.ResourceEntity
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.data.model.MemoLocation
import io.github.slopcommunistcooperative.meowmos.data.model.MemoLocationChange
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.data.model.PlatformUri
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.model.UserSettings
import io.github.slopcommunistcooperative.meowmos.data.model.suspendOnSuccess
import io.github.slopcommunistcooperative.meowmos.data.platform.AttachmentMetadataResolver
import io.github.slopcommunistcooperative.meowmos.data.platform.WidgetRefresher
import io.github.slopcommunistcooperative.meowmos.data.service.AccountService
import io.github.slopcommunistcooperative.meowmos.data.service.MemoService
import io.github.slopcommunistcooperative.meowmos.ext.updateUserSettings
import javax.inject.Inject

@HiltViewModel
class MemoInputViewModel @Inject constructor(
    private val memoService: MemoService,
    private val accountService: AccountService,
    private val settingsDataStore: DataStore<Settings>,
    private val widgetRefresher: WidgetRefresher,
    private val attachmentMetadataResolver: AttachmentMetadataResolver,
) : ViewModel() {
    val currentAccount = accountService.currentAccount
    val draft = settingsDataStore.data.map { settings ->
        settings.usersList.firstOrNull { it.accountKey == settings.currentUser }?.settings?.draft
    }
    val draftLocation = settingsDataStore.data.map { settings ->
        settings.usersList.firstOrNull { it.accountKey == settings.currentUser }?.settings?.draftLocation
    }
    val autosaveEnabled = settingsDataStore.data.map { settings ->
        settings.usersList.firstOrNull { it.accountKey == settings.currentUser }?.settings?.autosave ?: false
    }

    suspend fun lastMemoSpace(accountKey: String): MemoSpace? =
        settingsDataStore.data.first().usersList.firstOrNull { it.accountKey == accountKey }?.settings?.lastMemoSpace

    fun rememberMemoSpace(accountKey: String, space: MemoSpace?) {
        updateUserSettings(accountKey) { it.copy(lastMemoSpace = space) }
    }

    private val _uploadResources = MutableStateFlow<List<ResourceEntity>>(emptyList())
    val uploadResources: StateFlow<List<ResourceEntity>> = _uploadResources.asStateFlow()

    fun clearUploadResources() {
        _uploadResources.value = emptyList()
    }

    fun setUploadResources(resources: List<ResourceEntity>) {
        _uploadResources.value = resources.toList()
    }

    fun addUploadResources(resources: List<ResourceEntity>) {
        if (resources.isEmpty()) return
        _uploadResources.update { it + resources }
    }

    // Identifier of the memo row that autosave writes to; null until the first autosave creates it.
    @Volatile
    var autosaveIdentifier: String? = null
    private val autosaveMutex = Mutex()

    suspend fun autosave(content: String, visibility: MemoVisibility, tags: List<String>, clearDraftOnCreate: Boolean = false, location: MemoLocation? = null, space: String? = null): ApiResult<MemoEntity> = autosaveMutex.withLock {
        withContext(NonCancellable) {
            val repository = memoService.getRepository()
            val identifier = autosaveIdentifier
            if (identifier == null) {
                repository.createMemo(content, visibility, _uploadResources.value, tags, deferPush = true, location = location, space = space).also { response ->
                    response.suspendOnSuccess {
                        autosaveIdentifier = data.identifier
                        if (clearDraftOnCreate) {
                            updateDraft("")
                        }
                    }
                }
            } else {
                repository.updateMemo(identifier, content, null, visibility, tags, deferPush = true, location = MemoLocationChange(location), space = space)
            }
        }
    }

    suspend fun flushAutosave(content: String, visibility: MemoVisibility, tags: List<String>, clearDraftOnCreate: Boolean = false, location: MemoLocation? = null, space: String? = null): ApiResult<MemoEntity> {
        val response = autosave(content, visibility, tags, clearDraftOnCreate, location, space)
        response.suspendOnSuccess {
            // Not cancellable: flush drops the deferred push before enqueueing the real one
            withContext(NonCancellable) {
                autosaveIdentifier?.let { memoService.getRepository().flushPendingPush(it) }
            }
            widgetRefresher.refresh()
        }
        return response
    }

    // In viewModelScope, so it outlives the page's composition (leaving the app, app lock).
    fun flushAutosaveInBackground(content: String, visibility: MemoVisibility, tags: List<String>, clearDraftOnCreate: Boolean = false, location: MemoLocation? = null, space: String? = null) {
        viewModelScope.launch {
            flushAutosave(content, visibility, tags, clearDraftOnCreate, location, space)
        }
    }

    suspend fun discardEmptyAutosave() = autosaveMutex.withLock {
        withContext(NonCancellable) {
            val identifier = autosaveIdentifier ?: return@withContext
            memoService.getRepository().deleteMemo(identifier)
            autosaveIdentifier = null
        }
    }

    suspend fun loadMemo(identifier: String): MemoEntity? = memoService.getRepository().getMemo(identifier)

    suspend fun createMemo(content: String, visibility: MemoVisibility, tags: List<String>, location: MemoLocation? = null, space: String? = null): ApiResult<MemoEntity> = withContext(viewModelScope.coroutineContext) {
        val response = memoService.getRepository().createMemo(content, visibility, _uploadResources.value, tags, location = location, space = space)
        // Update widgets when a new memo is created
        response.suspendOnSuccess {
            widgetRefresher.refresh()
        }
        response
    }

    suspend fun editMemo(identifier: String, content: String, visibility: MemoVisibility, tags: List<String>, location: MemoLocation? = null, space: String? = null): ApiResult<MemoEntity> = withContext(viewModelScope.coroutineContext) {
        val response = memoService.getRepository().updateMemo(identifier, content, _uploadResources.value, visibility, tags, location = MemoLocationChange(location), space = space)
        // Update widgets when a memo is edited
        response.suspendOnSuccess {
            widgetRefresher.refresh()
        }
        response
    }

    fun updateDraft(content: String, location: MemoLocation? = null) {
        updateUserSettings { it.copy(draft = content, draftLocation = location) }
    }

    private fun updateUserSettings(accountKey: String? = null, transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            settingsDataStore.updateUserSettings(accountKey, transform)
        }
    }

    suspend fun upload(uri: PlatformUri, memoIdentifier: String?): ApiResult<ResourceEntity> = withContext(Dispatchers.IO) {
        // Held so an autosave cannot create the memo row while the file is being copied, which
        // would leave this resource unlinked (autosave updates never re-send resources).
        autosaveMutex.withLock {
            try {
                val metadata = attachmentMetadataResolver.resolve(uri)
                memoService.getRepository()
                    .createResource(metadata.filename, metadata.mimeType, uri, memoIdentifier ?: autosaveIdentifier)
                    .suspendOnSuccess {
                        _uploadResources.update { it + data }
                    }
            } catch (e: Exception) {
                ApiResult.Failure.Exception(e)
            }
        }
    }

    fun deleteResource(resourceIdentifier: String) = viewModelScope.launch {
        memoService.getRepository().deleteResource(resourceIdentifier).suspendOnSuccess {
            _uploadResources.update { list -> list.filterNot { it.identifier == resourceIdentifier } }
        }
    }
}
