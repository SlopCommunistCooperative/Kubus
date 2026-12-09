package io.github.slopcommunistcooperative.meowmos.data.service

import androidx.datastore.core.DataStore
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.platform.KubusLogger
import io.github.slopcommunistcooperative.meowmos.data.platform.NoOpKubusLogger
import io.github.slopcommunistcooperative.meowmos.ext.updateUserSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.coroutineContext

private const val EditorColdLoadMillis = 2_000L
private const val LogTag = "MemoSpaceCache"

class MemoSpaceCache(
    private val settings: DataStore<Settings>,
    private val logger: KubusLogger = NoOpKubusLogger,
    private val fetch: suspend (String) -> List<MemoSpace>?,
) {
    private val refreshMutex = Mutex()

    suspend fun cached(accountKey: String): List<MemoSpace>? = try {
        settings.data.first().usersList.firstOrNull { it.accountKey == accountKey }?.settings?.cachedMemoSpaces
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        logger.w(LogTag, "Could not read cached Spaces", error)
        null
    }

    suspend fun forEditor(accountKey: String): List<MemoSpace>? = cached(accountKey)
        ?: withTimeoutOrNull(EditorColdLoadMillis) {
            refreshMutex.withLock { cached(accountKey) ?: fetchAndStore(accountKey) }
        }

    suspend fun refresh(accountKey: String): List<MemoSpace>? =
        refreshMutex.withLock { fetchAndStore(accountKey) }

    private suspend fun fetchAndStore(accountKey: String): List<MemoSpace>? {
        val available = fetch(accountKey) ?: return null
        coroutineContext.ensureActive()
        try {
            settings.updateUserSettings(accountKey) { it.copy(cachedMemoSpaces = available) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.w(LogTag, "Could not cache Spaces", error)
        }
        return available
    }
}
