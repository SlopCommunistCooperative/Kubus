package io.github.slopcommunistcooperative.meowmos.data.local

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

fun createKubusDatabase(dbFilePath: String): KubusDatabase {
    return Room.databaseBuilder<KubusDatabase>(name = dbFilePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(*KubusDatabase.ALL_MIGRATIONS)
        .build()
}
