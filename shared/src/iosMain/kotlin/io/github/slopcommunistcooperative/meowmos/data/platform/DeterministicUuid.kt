package io.github.slopcommunistcooperative.meowmos.data.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_MD5
import platform.CoreCrypto.CC_MD5_DIGEST_LENGTH

@OptIn(ExperimentalForeignApi::class)
internal actual fun uuidV3FromString(input: String): String {
    val bytes = input.encodeToByteArray()
    val digest = UByteArray(CC_MD5_DIGEST_LENGTH)
    bytes.usePinned { inputPinned ->
        digest.usePinned { digestPinned ->
            CC_MD5(inputPinned.addressOf(0), bytes.size.convert(), digestPinned.addressOf(0))
        }
    }
    digest[6] = (digest[6] and 0x0Fu) or 0x30u
    digest[8] = (digest[8] and 0x3Fu) or 0x80u
    val hex = digest.joinToString("") { it.toString(16).padStart(2, '0') }
    return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20, 32)}"
}
