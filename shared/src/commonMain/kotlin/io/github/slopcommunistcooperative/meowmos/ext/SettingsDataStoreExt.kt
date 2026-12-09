package io.github.slopcommunistcooperative.meowmos.ext

import androidx.datastore.core.DataStore
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.model.UserSettings

suspend fun DataStore<Settings>.updateUserSettings(
    accountKey: String?,
    transform: (UserSettings) -> UserSettings,
) {
    updateData { settings ->
        val index = settings.usersList.indexOfFirst { it.accountKey == (accountKey ?: settings.currentUser) }
        if (index == -1) return@updateData settings
        val users = settings.usersList.toMutableList()
        val user = users[index]
        users[index] = user.copy(settings = transform(user.settings))
        settings.copy(usersList = users)
    }
}
