package io.github.slopcommunistcooperative.meowmos.data.local

import android.content.Context
import androidx.room.Room

private val databaseLock = Any()

@Volatile
private var cachedDatabase: KubusDatabase? = null

fun createKubusDatabase(context: Context): KubusDatabase {
    return cachedDatabase ?: synchronized(databaseLock) {
        cachedDatabase ?: Room.databaseBuilder(
            context.applicationContext,
            KubusDatabase::class.java,
            KubusDatabase.DATABASE_NAME,
        )
            .addMigrations(*KubusDatabase.ALL_MIGRATIONS)
            .build()
            .also { cachedDatabase = it }
    }
}
