package io.github.slopcommunistcooperative.meowmos.data.platform

import io.github.slopcommunistcooperative.meowmos.data.model.PlatformUri

/**
 * Multiplatform abstraction for storing and reading cached attachment files per account.
 */
interface PlatformFileStorage {
    fun saveBytes(accountKey: String, content: ByteArray, filename: String): PlatformUri
    fun saveFromUri(accountKey: String, sourceUri: PlatformUri, filename: String): PlatformUri
    fun deleteFile(uri: PlatformUri)
    fun deleteAccountFiles(accountKey: String)
    fun fileExists(uri: PlatformUri): Boolean
    fun fileLength(uri: PlatformUri): Long?
    fun readBytes(uri: PlatformUri): ByteArray?
}
