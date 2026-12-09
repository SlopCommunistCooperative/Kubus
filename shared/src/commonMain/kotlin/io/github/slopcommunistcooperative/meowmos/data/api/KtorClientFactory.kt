package io.github.slopcommunistcooperative.meowmos.data.api

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

val memosNetworkJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}

fun createMemosHttpClient(
    engine: HttpClientEngine,
    host: String,
    accessToken: String? = null,
    enableCalVerPathRewrite: Boolean = false,
): HttpClient {
    val normalizedHost = if (host.endsWith("/")) host else "$host/"
    return HttpClient(engine) {
        install(ContentNegotiation) {
            json(memosNetworkJson)
        }
        if (enableCalVerPathRewrite) {
            install(MemosApiPathPlugin) {
                this.host = normalizedHost
            }
        }
        defaultRequest {
            url(normalizedHost)
            if (!accessToken.isNullOrEmpty()) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        }
    }
}
