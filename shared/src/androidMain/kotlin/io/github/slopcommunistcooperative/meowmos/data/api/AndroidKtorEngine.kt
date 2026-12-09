package io.github.slopcommunistcooperative.meowmos.data.api

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.OkHttpClient

fun createAndroidKtorEngine(okHttpClient: OkHttpClient): HttpClientEngine =
    OkHttp.create {
        preconfigured = okHttpClient
    }
