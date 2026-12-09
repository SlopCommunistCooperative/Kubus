package io.github.slopcommunistcooperative.meowmos.data.api

import io.github.slopcommunistcooperative.meowmos.data.platform.PlatformLock
import io.github.slopcommunistcooperative.meowmos.data.platform.withPlatformLock
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.takeFrom
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.http.takeFrom
import kotlinx.coroutines.CancellationException

/**
 * Memos 26.10.0 (calendar versioning) dropped the `v1` marker from the REST API:
 * `/api/v1/...` became `/api/...`, and the old routes answer `410 Gone`.
 *
 * MemosV1ApiClient keeps its `api/v1/...` paths so Memos 0.27–0.31 keep working.
 * This Ktor client plugin detects, once per server, whether the unversioned API is in use
 * and rewrites the request paths accordingly. A `410 Gone` on a legacy path also
 * switches the server to the unversioned API and retries the request.
 */
internal class MemosApiPathConfig {
    var host: String = ""
}

internal object MemosApiPathCache {
    private const val CALVER_FIRST_MAJOR = 26
    private val VERSION_REGEX = Regex("\"version\"\\s*:\\s*\"v?(\\d+)\\.")
    private val lock = PlatformLock()
    private val unversionedServers = mutableMapOf<String, Boolean>()

    fun get(key: String): Boolean? = withPlatformLock(lock) { unversionedServers[key] }

    fun put(key: String, unversioned: Boolean) = withPlatformLock(lock) {
        unversionedServers[key] = unversioned
    }

    fun clear() = withPlatformLock(lock) { unversionedServers.clear() }

    fun isCalVerBody(body: String): Boolean {
        val major = VERSION_REGEX.find(body)?.groupValues?.get(1)?.toIntOrNull()
        return major != null && major >= CALVER_FIRST_MAJOR
    }
}

internal val MemosApiPathPlugin = createClientPlugin("MemosApiPathPlugin", ::MemosApiPathConfig) {
    val rawHost = pluginConfig.host
    val baseUrl = runCatching { Url(rawHost) }.getOrNull()
    val basePath = baseUrl?.encodedPath?.let { path ->
        when {
            path.isEmpty() -> "/"
            path.endsWith("/") -> path
            else -> "$path/"
        }
    } ?: "/"
    val legacyPrefix = basePath + "api/v1/"
    val cacheKey = baseUrl?.let { "${it.protocol.name}://${it.host}:${it.port}$basePath" } ?: rawHost

    fun rewriteRequest(original: HttpRequestBuilder, reqPath: String): HttpRequestBuilder {
        val rewritten = HttpRequestBuilder().takeFrom(original)
        val newPath = basePath + "api/" + reqPath.removePrefix(legacyPrefix)
        rewritten.url.encodedPath = newPath
        return rewritten
    }

    on(Send) { request ->
        val base = baseUrl ?: return@on proceed(request)
        val reqUrl = request.url.build()
        val reqPath = reqUrl.encodedPath
        if (reqUrl.host != base.host ||
            reqUrl.port != base.port ||
            !reqPath.startsWith(legacyPrefix)
        ) {
            return@on proceed(request)
        }

        val cached = MemosApiPathCache.get(cacheKey)
        val unversioned = cached ?: run {
            val probeRequest = HttpRequestBuilder().apply {
                method = HttpMethod.Get
                url.takeFrom(
                    URLBuilder(base).apply {
                        encodedPath = basePath + "api/instance/profile"
                        parameters.clear()
                    }
                )
                header(HttpHeaders.Accept, "application/json")
            }
            try {
                val probeCall = proceed(probeRequest)
                val probeResp = probeCall.response
                val isUnversioned = if (!probeResp.status.isSuccess()) {
                    false
                } else {
                    val contentType = probeResp.headers[HttpHeaders.ContentType].orEmpty()
                    if (!contentType.contains("json", ignoreCase = true)) {
                        false
                    } else {
                        MemosApiPathCache.isCalVerBody(probeResp.bodyAsText())
                    }
                }
                MemosApiPathCache.put(cacheKey, isUnversioned)
                isUnversioned
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        }

        if (unversioned == true) {
            return@on proceed(rewriteRequest(request, reqPath))
        }

        val call = proceed(request)
        if (call.response.status.value == 410) {
            MemosApiPathCache.put(cacheKey, true)
            return@on proceed(rewriteRequest(request, reqPath))
        }
        call
    }
}
