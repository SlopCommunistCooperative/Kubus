package io.github.slopcommunistcooperative.meowmos.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.slopcommunistcooperative.meowmos.data.api.safeApiCall
import io.github.slopcommunistcooperative.meowmos.data.model.getOrNull
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.slopcommunistcooperative.meowmos.data.api.MemosProfile
import io.github.slopcommunistcooperative.meowmos.data.api.MemosV0Api
import io.github.slopcommunistcooperative.meowmos.data.api.MemosV1Api
import io.github.slopcommunistcooperative.meowmos.data.model.Account
import io.github.slopcommunistcooperative.meowmos.data.model.PlatformUri
import io.github.slopcommunistcooperative.meowmos.data.platform.AppStrings
import io.github.slopcommunistcooperative.meowmos.data.service.AccountService
import io.github.slopcommunistcooperative.meowmos.data.service.LocalBackupService
import io.github.slopcommunistcooperative.meowmos.data.service.LocalImportPreview
import io.github.slopcommunistcooperative.meowmos.data.service.LocalImportResult
import io.github.slopcommunistcooperative.meowmos.data.service.PreparedLocalImport

@HiltViewModel(assistedFactory = AccountViewModel.AccountViewModelFactory::class)
class AccountViewModel @AssistedInject constructor(
    @Assisted val selectedAccountKey: String,
    private val accountService: AccountService,
    private val localBackupService: LocalBackupService,
    private val strings: AppStrings,
): ViewModel() {
    sealed class RemoteApi {
        class MemosV0(val api: MemosV0Api): RemoteApi()
        class MemosV1(val api: MemosV1Api): RemoteApi()
    }

    @AssistedFactory
    interface AccountViewModelFactory {
        fun create(selectedAccountKey: String): AccountViewModel
    }

    private val selectedAccount = accountService.accounts.map { accounts ->
        accounts.firstOrNull { it.accountKey() == selectedAccountKey }
    }
    val selectedAccountState = selectedAccount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    private val memosApi = selectedAccount.map { account ->
        when (account) {
            is Account.MemosV0 -> {
                val (_, api) = accountService.createMemosV0Client(account.info.host, account.info.accessToken)
                return@map RemoteApi.MemosV0(api)
            }
            is Account.MemosV1 -> {
                val (_, api) = accountService.createMemosV1Client(account.info.host, account.info.accessToken)
                return@map RemoteApi.MemosV1(api)
            }
            else -> null
        }
    }

    private val _instanceProfile = MutableStateFlow<MemosProfile?>(null)
    val instanceProfile: StateFlow<MemosProfile?> = _instanceProfile.asStateFlow()

    suspend fun loadInstanceProfile() = withContext(viewModelScope.coroutineContext) {
        when (val memosApi = memosApi.firstOrNull()) {
            is RemoteApi.MemosV0 -> {
                val profile = safeApiCall { memosApi.api.status() }.getOrNull()?.profile
                _instanceProfile.value = profile
            }
            is RemoteApi.MemosV1 -> {
                val profile = safeApiCall { memosApi.api.getProfile() }.getOrNull()
                _instanceProfile.value = profile
            }
            else -> {
                _instanceProfile.value = null
            }
        }
    }

    suspend fun transferLocalMemos(targetAccountKey: String): Result<Int> = withContext(viewModelScope.coroutineContext + Dispatchers.IO) {
        if (selectedAccountKey != Account.Local().accountKey()) {
            return@withContext Result.failure(IllegalStateException(strings.transferLocalAccountOnly))
        }
        runCatching {
            accountService.copyLocalMemosToAccount(targetAccountKey)
        }
    }

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy.asStateFlow()

    private val _importPreview = MutableStateFlow<LocalImportPreview?>(null)
    val importPreview: StateFlow<LocalImportPreview?> = _importPreview.asStateFlow()

    private val _importResult = MutableStateFlow<LocalImportResult?>(null)
    val importResult: StateFlow<LocalImportResult?> = _importResult.asStateFlow()

    private val _backupError = MutableStateFlow<String?>(null)
    val backupError: StateFlow<String?> = _backupError.asStateFlow()

    private val _exportSucceeded = MutableStateFlow(false)
    val exportSucceeded: StateFlow<Boolean> = _exportSucceeded.asStateFlow()

    private var preparedImport: PreparedLocalImport? = null

    fun exportLocalAccount(destinationUri: PlatformUri) = backupOperation {
        localBackupService.export(destinationUri)
        _exportSucceeded.value = true
    }

    fun prepareLocalImport(sourceUri: PlatformUri) = backupOperation {
        dismissImportPreview()
        val prepared = localBackupService.prepareImport(sourceUri)
        preparedImport = prepared
        _importPreview.value = prepared.preview
    }

    fun restoreLocalImport() = backupOperation {
        val prepared = preparedImport ?: return@backupOperation
        preparedImport = null
        _importPreview.value = null
        try {
            _importResult.value = localBackupService.restore(prepared)
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { prepared.close() }
        }
    }

    fun dismissImportPreview() {
        val prepared = preparedImport
        preparedImport = null
        _importPreview.value = null
        if (prepared != null) CoroutineScope(Dispatchers.IO).launch { prepared.close() }
    }

    fun clearBackupMessage() {
        _backupError.value = null
        _importResult.value = null
        _exportSucceeded.value = false
    }

    private fun backupOperation(action: suspend () -> Unit) {
        if (_backupBusy.value || selectedAccountKey != Account.Local().accountKey()) return
        _backupBusy.value = true
        clearBackupMessage()
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _backupError.value = error.localizedMessage ?: strings.localBackupReadWriteFailed
            } finally {
                _backupBusy.value = false
            }
        }
    }

    override fun onCleared() {
        dismissImportPreview()
    }
}
