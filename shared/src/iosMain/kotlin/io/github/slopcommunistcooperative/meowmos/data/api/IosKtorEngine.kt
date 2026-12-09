package io.github.slopcommunistcooperative.meowmos.data.api

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin

fun createIosKtorEngine(): HttpClientEngine = Darwin.create()
