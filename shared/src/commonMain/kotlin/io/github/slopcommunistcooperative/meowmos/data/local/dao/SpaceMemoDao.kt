package io.github.slopcommunistcooperative.meowmos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import io.github.slopcommunistcooperative.meowmos.data.local.entity.SpaceMemoEntity
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface SpaceMemoDao {
    @Query("SELECT * FROM space_memos WHERE accountKey = :accountKey AND archived = 0 AND isDeleted = 0 ORDER BY pinned DESC, date DESC")
    fun observeActiveSpaceMemos(accountKey: String): Flow<List<SpaceMemoEntity>>

    @Query(
        """
        SELECT * FROM space_memos
        WHERE accountKey = :accountKey AND space = :space AND archived = 0 AND isDeleted = 0
        ORDER BY pinned DESC, date DESC
        """
    )
    fun observeSpaceMemos(accountKey: String, space: String): Flow<List<SpaceMemoEntity>>

    @Query(
        """
        SELECT * FROM space_memos
        WHERE accountKey = :accountKey AND space = :space
        """
    )
    suspend fun getSpaceMemosForSync(accountKey: String, space: String): List<SpaceMemoEntity>

    @Query("SELECT * FROM space_memos WHERE accountKey = :accountKey AND needsSync = 1")
    suspend fun getUnsyncedSpaceMemos(accountKey: String): List<SpaceMemoEntity>

    @Query("SELECT COUNT(*) FROM space_memos WHERE accountKey = :accountKey AND (needsSync = 1 OR hasConflict = 1)")
    suspend fun countUnsyncedSpaceMemos(accountKey: String): Int

    @Query("SELECT * FROM space_memos WHERE accountKey = :accountKey AND remoteId = :remoteId")
    suspend fun getByRemoteId(accountKey: String, remoteId: String): SpaceMemoEntity?

    @Upsert
    suspend fun upsert(memo: SpaceMemoEntity)

    @Transaction
    suspend fun upsertIfUnchanged(memo: SpaceMemoEntity, expectedLastModified: Instant): Boolean {
        val current = getByRemoteId(memo.accountKey, memo.remoteId) ?: return false
        if (current.lastModified != expectedLastModified) {
            return false
        }
        upsert(memo)
        return true
    }

    @Query("DELETE FROM space_memos WHERE accountKey = :accountKey AND remoteId = :remoteId")
    suspend fun delete(accountKey: String, remoteId: String)

    @Query("DELETE FROM space_memos WHERE accountKey = :accountKey")
    suspend fun deleteByAccount(accountKey: String)
}
