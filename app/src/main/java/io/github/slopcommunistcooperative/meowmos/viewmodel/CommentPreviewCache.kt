package io.github.slopcommunistcooperative.meowmos.viewmodel

import androidx.collection.LruCache
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal const val COMMENT_PREVIEW_SIZE = 3

internal class CommentPreviewCache(
    private val read: suspend (accountKey: String, parent: String) -> ApiResult<Pair<List<Memo>, String?>>,
) {
    private val pages = LruCache<Pair<String, String>, Pair<List<Memo>, String?>>(64)
    private var writeEpoch = 0
    private val _generation = MutableStateFlow(0)
    val generation: StateFlow<Int> = _generation.asStateFlow()

    fun peek(accountKey: String, parent: String): List<Memo> = pages[accountKey to parent]?.first.orEmpty()

    suspend fun load(accountKey: String, parent: String): ApiResult<Pair<List<Memo>, String?>> {
        val key = accountKey to parent
        pages[key]?.let { return ApiResult.Success(it) }
        val epoch = writeEpoch
        val response = read(accountKey, parent)
        if (response is ApiResult.Success && epoch == writeEpoch) {
            pages.put(key, response.data)
        }
        return response
    }

    fun invalidate(accountKey: String, parent: String) {
        writeEpoch++
        pages.remove(accountKey to parent)
    }

    fun clear() {
        writeEpoch++
        pages.evictAll()
        _generation.update { it + 1 }
    }
}
