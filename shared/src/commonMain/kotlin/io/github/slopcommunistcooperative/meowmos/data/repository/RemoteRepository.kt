package io.github.slopcommunistcooperative.meowmos.data.repository

import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.data.model.Memo
import io.github.slopcommunistcooperative.meowmos.data.model.MemoLocation
import io.github.slopcommunistcooperative.meowmos.data.model.MemoLocationChange
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import io.github.slopcommunistcooperative.meowmos.data.model.Resource
import io.github.slopcommunistcooperative.meowmos.data.model.User
import kotlin.time.Instant

abstract class RemoteRepository {
    abstract val accountKey: String

    abstract suspend fun listComments(
        parent: String,
        pageSize: Int,
        pageToken: String? = null,
    ): ApiResult<Pair<List<Memo>, String?>>

    abstract suspend fun createComment(
        parent: String,
        content: String,
        visibility: MemoVisibility,
        space: String?,
    ): ApiResult<Memo>

    abstract suspend fun listMemos(): ApiResult<List<Memo>>
    abstract suspend fun listArchivedMemos(): ApiResult<List<Memo>>

    open suspend fun getMemo(remoteId: String): ApiResult<Memo> =
        ApiResult.Failure.Exception(UnsupportedOperationException("getMemo not supported"))

    abstract suspend fun createMemo(
        content: String,
        visibility: MemoVisibility,
        resourceRemoteIds: List<String>,
        tags: List<String>? = null,
        createdAt: Instant? = null,
        location: MemoLocation? = null,
        space: String? = null,
    ): ApiResult<Memo>

    abstract suspend fun updateMemo(
        remoteId: String,
        content: String? = null,
        resourceRemoteIds: List<String>? = null,
        visibility: MemoVisibility? = null,
        tags: List<String>? = null,
        pinned: Boolean? = null,
        archived: Boolean? = null,
        location: MemoLocationChange? = null,
        space: String? = null,
    ): ApiResult<Memo>

    abstract suspend fun deleteMemo(remoteId: String): ApiResult<Unit>

    abstract suspend fun listResources(): ApiResult<List<Resource>>

    abstract suspend fun createResource(
        filename: String,
        mimeType: String?,
        contentLength: Long?,
        readBytes: suspend () -> ByteArray,
        memoRemoteId: String? = null,
    ): ApiResult<Resource>

    abstract suspend fun deleteResource(remoteId: String): ApiResult<Unit>
    abstract suspend fun getCurrentUser(): ApiResult<User>
}
