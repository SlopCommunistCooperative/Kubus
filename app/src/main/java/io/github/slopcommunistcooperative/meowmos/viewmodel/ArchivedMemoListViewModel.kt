package io.github.slopcommunistcooperative.meowmos.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.model.suspendOnSuccess
import io.github.slopcommunistcooperative.meowmos.data.service.MemoService
import io.github.slopcommunistcooperative.meowmos.ext.suspendOnErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class ArchivedMemoListViewModel @Inject constructor(
    private val memoService: MemoService
) : ViewModel() {
    private val _memos = MutableStateFlow<List<MemoEntity>>(emptyList())
    val memos: StateFlow<List<MemoEntity>> = _memos.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadMemos() = viewModelScope.launch {
        memoService.getRepository().listArchivedMemos().suspendOnSuccess {
            _memos.value = data
            _errorMessage.value = null
        }.suspendOnErrorMessage {
            _errorMessage.value = it
        }
    }

    suspend fun restoreMemo(identifier: String) = withContext(viewModelScope.coroutineContext) {
        memoService.getRepository().restoreMemo(identifier).suspendOnSuccess {
            _memos.update { list -> list.filterNot { it.identifier == identifier } }
        }
    }

    suspend fun deleteMemo(identifier: String) = withContext(viewModelScope.coroutineContext) {
        memoService.getRepository().deleteMemo(identifier).suspendOnSuccess {
            _memos.update { list -> list.filterNot { it.identifier == identifier } }
        }
    }
}
