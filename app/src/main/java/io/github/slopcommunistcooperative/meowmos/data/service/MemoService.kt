package io.github.slopcommunistcooperative.meowmos.data.service

import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.model.SyncStatus
import io.github.slopcommunistcooperative.meowmos.data.repository.AbstractMemoRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class MemoService @Inject constructor(
    private val accountService: AccountService,
) {
    private var lastSyncedRepository: AbstractMemoRepository? = null
    private var lastSyncTime = 0L
    private val syncThreshold = 5000L
    private val syncMutex = Mutex()

    suspend fun getRepository(): AbstractMemoRepository {
        return accountService.getRepository()
    }

    val syncStatus: Flow<SyncStatus> = accountService.currentAccount.flatMapLatest {
        accountService.getRepository().syncStatus
    }

    val memos: Flow<List<MemoEntity>> = accountService.currentAccount.flatMapLatest {
        accountService.getRepository().observeMemos()
    }

    suspend fun sync(force: Boolean): ApiResult<Unit> {
        return syncMutex.withLock {
            val repo = getRepository()
            val now = System.currentTimeMillis()
            if (!force && repo === lastSyncedRepository && (now - lastSyncTime) <= syncThreshold) {
                return@withLock ApiResult.Success(Unit)
            }

            val result = repo.sync()
            if (result is ApiResult.Success) {
                lastSyncedRepository = repo
                lastSyncTime = now
            }
            result
        }
    }
}
