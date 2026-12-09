package io.github.slopcommunistcooperative.meowmos.data.platform

import io.github.slopcommunistcooperative.meowmos.data.api.MemosV0Api
import io.github.slopcommunistcooperative.meowmos.data.api.MemosV1Api

/**
 * Platform factory for creating Ktor-backed Memos API clients (injecting platform engine,
 * mTLS, cookie jar, and host-scoped Authorization handling).
 */
interface PlatformHttpClientFactory {
    fun createMemosV0Api(host: String, accessToken: String?): MemosV0Api
    fun createMemosV1Api(host: String, accessToken: String?): MemosV1Api
    fun onActiveAccountChanged(host: String?, accessToken: String?) {}
}
