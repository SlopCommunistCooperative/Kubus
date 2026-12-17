package io.github.slopcommunistcooperative.meowmos.data.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosTokenStorage(
    private val serviceName: String = "io.github.slopcommunistcooperative.meowmos.tokens",
) : TokenStorage {

    override fun saveToken(accountKey: String, accessToken: String) {
        if (accessToken.isBlank()) {
            removeToken(accountKey)
            return
        }
        removeToken(accountKey)
        val tokenData = (accessToken as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val query = createBaseQuery(accountKey) ?: return
        CFDictionaryAddValue(query, kSecValueData, CFBridgingRetain(tokenData))
        CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
        SecItemAdd(query, null)
    }

    override fun getToken(accountKey: String): String? = memScoped {
        val query = createBaseQuery(accountKey) ?: return null
        CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
        CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
        val result = alloc<CFTypeRefVar>()
        val status = SecItemCopyMatching(query, result.ptr)
        if (status != errSecSuccess) return null
        val data = CFBridgingRelease(result.value) as? NSData ?: return null
        val size = data.length.toInt()
        if (size == 0) return ""
        val bytes = ByteArray(size)
        val src = data.bytes ?: return null
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), src, data.length)
        }
        bytes.decodeToString()
    }

    override fun removeToken(accountKey: String) {
        val query = createBaseQuery(accountKey) ?: return
        SecItemDelete(query)
    }

    private fun createBaseQuery(accountKey: String): CFMutableDictionaryRef? {
        val dict = CFDictionaryCreateMutable(
            kCFAllocatorDefault,
            6,
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr,
        ) ?: return null
        CFDictionaryAddValue(dict, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(dict, kSecAttrService, CFBridgingRetain(serviceName))
        CFDictionaryAddValue(dict, kSecAttrAccount, CFBridgingRetain(accountKey))
        return dict
    }
}
