package io.github.slopcommunistcooperative.meowmos

import androidx.datastore.core.DataStore
import io.github.slopcommunistcooperative.meowmos.data.local.KubusDatabase
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.platform.AppStrings
import io.github.slopcommunistcooperative.meowmos.data.platform.DefaultAppStrings
import io.github.slopcommunistcooperative.meowmos.data.platform.KubusLogger
import io.github.slopcommunistcooperative.meowmos.data.platform.NoOpKubusLogger
import io.github.slopcommunistcooperative.meowmos.data.platform.PlatformFileStorage
import io.github.slopcommunistcooperative.meowmos.data.platform.PlatformHttpClientFactory
import io.github.slopcommunistcooperative.meowmos.data.platform.TokenStorage
import io.github.slopcommunistcooperative.meowmos.data.service.AccountService
import io.github.slopcommunistcooperative.meowmos.data.service.MemoService

/**
 * DI-framework-free assembly entry point for the KMP :shared core.
 * Android bridges this through Hilt; iOS constructs it directly from Swift.
 */
class KubusSharedGraph(
    val database: KubusDatabase,
    val settingsDataStore: DataStore<Settings>,
    val fileStorage: PlatformFileStorage,
    val tokenStorage: TokenStorage,
    val httpClientFactory: PlatformHttpClientFactory,
    val strings: AppStrings = DefaultAppStrings,
    val logger: KubusLogger = NoOpKubusLogger,
) {
    val accountService: AccountService = AccountService(
        settingsDataStore = settingsDataStore,
        httpClientFactory = httpClientFactory,
        database = database,
        fileStorage = fileStorage,
        secureTokenStorage = tokenStorage,
        strings = strings,
    )

    val memoService: MemoService = MemoService(accountService)
}
