package io.github.slopcommunistcooperative.meowmos.ext

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStoreFile
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.model.UserSettings
import io.github.slopcommunistcooperative.meowmos.util.createSettingsDataStore
import okio.Path.Companion.toPath

private val settingsDataStoreLock = Any()

@Volatile
private var cachedSettingsDataStore: DataStore<Settings>? = null

val Context.settingsDataStore: DataStore<Settings>
    get() = cachedSettingsDataStore ?: synchronized(settingsDataStoreLock) {
        cachedSettingsDataStore ?: createSettingsDataStore {
            applicationContext.dataStoreFile("settings_v3.json").absolutePath.toPath()
        }.also { cachedSettingsDataStore = it }
    }

internal suspend fun Context.updateUserSettings(
    accountKey: String?,
    transform: (UserSettings) -> UserSettings,
) = settingsDataStore.updateUserSettings(accountKey, transform)
