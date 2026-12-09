package io.github.slopcommunistcooperative.meowmos.data.platform

/**
 * Platform-backed secure credential storage (Android Keystore / iOS Keychain).
 */
interface TokenStorage {
    fun saveToken(accountKey: String, accessToken: String)
    fun getToken(accountKey: String): String?
    fun removeToken(accountKey: String)
}
