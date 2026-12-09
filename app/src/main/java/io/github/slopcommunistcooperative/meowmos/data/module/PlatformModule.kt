package io.github.slopcommunistcooperative.meowmos.data.module

import android.content.Context
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.datastore.core.DataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.slopcommunistcooperative.meowmos.KubusSharedGraph
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.KubusDatabase
import io.github.slopcommunistcooperative.meowmos.data.model.Settings
import io.github.slopcommunistcooperative.meowmos.data.platform.AppStrings
import io.github.slopcommunistcooperative.meowmos.data.platform.AttachmentMetadataResolver
import io.github.slopcommunistcooperative.meowmos.data.platform.KubusLogger
import io.github.slopcommunistcooperative.meowmos.data.platform.PlatformFileStorage
import io.github.slopcommunistcooperative.meowmos.data.platform.PlatformHttpClientFactory
import io.github.slopcommunistcooperative.meowmos.data.platform.ResolvedAttachmentMetadata
import io.github.slopcommunistcooperative.meowmos.data.platform.TokenStorage
import io.github.slopcommunistcooperative.meowmos.data.platform.WidgetRefresher
import io.github.slopcommunistcooperative.meowmos.data.service.AccountService
import io.github.slopcommunistcooperative.meowmos.data.service.MemoService
import io.github.slopcommunistcooperative.meowmos.data.service.SecureTokenStorage
import timber.log.Timber
import io.github.slopcommunistcooperative.meowmos.ext.settingsDataStore
import io.github.slopcommunistcooperative.meowmos.ext.toAndroidUri
import io.github.slopcommunistcooperative.meowmos.util.AppLanguage
import io.github.slopcommunistcooperative.meowmos.widget.WidgetUpdater
import javax.inject.Singleton
import kotlin.uuid.Uuid

@Module
@InstallIn(SingletonComponent::class)
object PlatformModule {

    @Singleton
    @Provides
    fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Settings> {
        return context.settingsDataStore
    }

    @Singleton
    @Provides
    fun provideTokenStorage(secureTokenStorage: SecureTokenStorage): TokenStorage = secureTokenStorage

    @Singleton
    @Provides
    fun providePlatformHttpClientFactory(factory: AndroidHttpClientFactory): PlatformHttpClientFactory = factory

    @Singleton
    @Provides
    fun provideKubusSharedGraph(
        database: KubusDatabase,
        settingsDataStore: DataStore<Settings>,
        fileStorage: PlatformFileStorage,
        tokenStorage: TokenStorage,
        httpClientFactory: PlatformHttpClientFactory,
        strings: AppStrings,
        logger: KubusLogger,
    ): KubusSharedGraph = KubusSharedGraph(
        database = database,
        settingsDataStore = settingsDataStore,
        fileStorage = fileStorage,
        tokenStorage = tokenStorage,
        httpClientFactory = httpClientFactory,
        strings = strings,
        logger = logger,
    )

    @Singleton
    @Provides
    fun provideAccountService(graph: KubusSharedGraph): AccountService = graph.accountService

    @Singleton
    @Provides
    fun provideMemoService(graph: KubusSharedGraph): MemoService = graph.memoService

    @Singleton
    @Provides
    fun provideWidgetRefresher(@ApplicationContext context: Context): WidgetRefresher {
        return WidgetRefresher {
            WidgetUpdater.updateWidgets(context)
        }
    }

    @Singleton
    @Provides
    fun provideAppStrings(@ApplicationContext context: Context): AppStrings {
        return AndroidAppStrings(context)
    }

    @Singleton
    @Provides
    fun provideKubusLogger(): KubusLogger = object : KubusLogger {
        override fun d(tag: String, message: String) {
            Timber.tag(tag).d(message)
        }

        override fun w(tag: String, message: String, throwable: Throwable?) {
            if (throwable != null) Timber.tag(tag).w(throwable, message) else Timber.tag(tag).w(message)
        }

        override fun e(tag: String, message: String, throwable: Throwable?) {
            if (throwable != null) Timber.tag(tag).e(throwable, message) else Timber.tag(tag).e(message)
        }
    }

    @Singleton
    @Provides
    fun provideAttachmentMetadataResolver(@ApplicationContext context: Context): AttachmentMetadataResolver {
        return AttachmentMetadataResolver { platformUri ->
            val uri = platformUri.toAndroidUri()
            val mimeType = context.contentResolver.getType(uri)
            val extension = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            val displayName = try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index == -1) null else cursor.getString(index)
                }
            } catch (_: Exception) {
                null
            }
            val filename = displayName
                ?: ("attachment_${Uuid.random()}" + if (extension.isNullOrBlank()) "" else ".$extension")
            ResolvedAttachmentMetadata(filename = filename, mimeType = mimeType)
        }
    }
}

private class AndroidAppStrings(
    private val context: Context,
) : AppStrings {
    private fun getString(resId: Int, vararg args: Any): String {
        val localized = AppLanguage.localized(context)
        return if (args.isEmpty()) localized.getString(resId) else localized.getString(resId, *args)
    }

    override val invalidAccessToken: String get() = getString(R.string.invalid_access_token)
    override val accessTokenInvalidRelogin: String get() = getString(R.string.access_token_invalid_relogin)
    override val invalidServer: String get() = getString(R.string.invalid_server)
    override val memosLoginVersionHigherWarning: String get() = getString(R.string.memos_login_version_higher_warning)
    override val memosSyncVersionHigherWarning: String get() = getString(R.string.memos_sync_version_higher_warning)
    override val memoNotFound: String get() = getString(R.string.memo_not_found)
    override val resourceNotFound: String get() = getString(R.string.resource_not_found)
    override val invalidDownloadedFile: String get() = getString(R.string.invalid_downloaded_file)
    override val downloadedFileNotExist: String get() = getString(R.string.downloaded_file_not_exist)
    override val syncPartialFailures: String get() = getString(R.string.sync_partial_failures)
    override val syncMemoFailed: String get() = getString(R.string.sync_memo_failed)
    override val syncResourceFailed: String get() = getString(R.string.sync_resource_failed)
    override val syncDeleteResourceFailed: String get() = getString(R.string.sync_delete_resource_failed)
    override val attachmentUploadFailed: String get() = getString(R.string.attachment_upload_failed)
    override val transferLocalAccountOnly: String get() = getString(R.string.transfer_local_account_only)
    override val localBackupReadWriteFailed: String get() = getString(R.string.local_backup_read_write_failed)

    override fun memosSupportedVersions(v0Min: String, v1Min: String, maxRange: String): String {
        return getString(R.string.memos_supported_versions, v0Min, v1Min, maxRange)
    }

    override fun missingAttachmentFile(filename: String): String {
        return getString(R.string.missing_attachment_file, filename)
    }
}
