package io.github.slopcommunistcooperative.meowmos.data.service

import androidx.datastore.core.DataStore
import io.github.slopcommunistcooperative.meowmos.data.model.MemoSpace
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.model.UserData
import io.github.slopcommunistcooperative.meowmos.data.model.UserSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoSpaceCacheTest {
    private val family = MemoSpace("spaces/family", "Family")
    private val team = MemoSpace("spaces/team", "Team")

    @Test fun aWarmEditorDoesNotWaitForRefreshAndKeepsItsOpeningSnapshot() = runTest {
        val store = settings(cached = listOf(family))
        val started = CompletableDeferred<Unit>()
        val reply = CompletableDeferred<List<MemoSpace>>()
        val cache = MemoSpaceCache(store) {
            started.complete(Unit)
            reply.await()
        }
        val refreshing = async { cache.refresh("account-a") }
        started.await()
        val openedWith = cache.forEditor("account-a")
        assertEquals(listOf(family), openedWith)

        reply.complete(listOf(family, team))
        refreshing.await()
        assertEquals(listOf(family), openedWith)
        assertEquals(listOf(family, team), cache.forEditor("account-a"))
    }

    @Test fun aColdReadPersistsMembershipsOnlyForTheRequestedAccount() = runTest {
        val store = settings()
        val cache = MemoSpaceCache(store) { accountKey ->
            when (accountKey) {
                "account-a" -> listOf(family)
                "account-b" -> emptyList()
                else -> error(accountKey)
            }
        }
        assertEquals(listOf(family), cache.forEditor("account-a"))
        assertNull(cache.cached("account-b"))
        assertEquals(emptyList<MemoSpace>(), cache.forEditor("account-b"))

        val reopened = MemoSpaceCache(store) { error("Known lists must not go to the network") }
        assertEquals(listOf(family), reopened.forEditor("account-a"))
        assertEquals(emptyList<MemoSpace>(), reopened.forEditor("account-b"))
    }

    @Test fun aFailedRefreshKeepsTheOfflineSnapshot() = runTest {
        val cache = MemoSpaceCache(settings(cached = listOf(family))) { null }
        assertNull(cache.refresh("account-a"))
        assertEquals(listOf(family), cache.forEditor("account-a"))
        assertNull(cache.forEditor("account-b"))
        assertNull(cache.cached("account-b"))
    }

    @Test fun anUnresponsiveColdReadLeavesNoFalseEmptySnapshot() = runTest {
        val cache = MemoSpaceCache(settings()) { awaitCancellation() }
        assertNull(cache.forEditor("account-a"))
        assertNull(cache.cached("account-a"))
    }

    private fun settings(cached: List<MemoSpace>? = null): DataStore<Settings> = object : DataStore<Settings> {
        override val data = MutableStateFlow(
            Settings(usersList = listOf(
                UserData(accountKey = "account-a", settings = UserSettings(cachedMemoSpaces = cached)),
                UserData(accountKey = "account-b"),
            ))
        )

        override suspend fun updateData(transform: suspend (Settings) -> Settings): Settings =
            transform(data.value).also { data.value = it }
    }
}
