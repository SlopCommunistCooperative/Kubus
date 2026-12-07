package io.github.slopcommunistcooperative.meowmos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.slopcommunistcooperative.meowmos.data.local.dao.MemoDao
import io.github.slopcommunistcooperative.meowmos.data.local.dao.SpaceMemoDao
import io.github.slopcommunistcooperative.meowmos.data.local.entity.MemoEntity
import io.github.slopcommunistcooperative.meowmos.data.local.entity.ResourceEntity
import io.github.slopcommunistcooperative.meowmos.data.local.entity.SpaceMemoEntity

@Database(
    entities = [MemoEntity::class, ResourceEntity::class, SpaceMemoEntity::class],
    version = 4
)
@TypeConverters(Converters::class)
abstract class KubusDatabase : RoomDatabase() {
    abstract fun memoDao(): MemoDao
    abstract fun spaceMemoDao(): SpaceMemoDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memos ADD COLUMN location_placeholder TEXT")
                db.execSQL("ALTER TABLE memos ADD COLUMN location_latitude REAL")
                db.execSQL("ALTER TABLE memos ADD COLUMN location_longitude REAL")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memos ADD COLUMN space TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `space_memos` (
                        `accountKey` TEXT NOT NULL,
                        `remoteId` TEXT NOT NULL,
                        `space` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `visibility` TEXT NOT NULL,
                        `pinned` INTEGER NOT NULL,
                        `archived` INTEGER NOT NULL,
                        `creatorId` TEXT,
                        `creatorName` TEXT,
                        `resourcesJson` TEXT NOT NULL,
                        `needsSync` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        `lastModified` INTEGER NOT NULL,
                        `lastSyncedAt` INTEGER,
                        `baseContent` TEXT,
                        `resourcesEdited` INTEGER NOT NULL,
                        `hasConflict` INTEGER NOT NULL,
                        `conflictRemoteContent` TEXT,
                        `conflictRemoteUpdatedAt` INTEGER,
                        `conflictRemoteVisibility` TEXT,
                        `conflictRemotePinned` INTEGER,
                        `syncError` TEXT,
                        `location_placeholder` TEXT,
                        `location_latitude` REAL,
                        `location_longitude` REAL,
                        PRIMARY KEY(`accountKey`, `remoteId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_space_memos_accountKey_space` ON `space_memos` (`accountKey`, `space`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: KubusDatabase? = null

        fun getDatabase(context: Context): KubusDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KubusDatabase::class.java,
                    "meowmos_database_localfirst"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
