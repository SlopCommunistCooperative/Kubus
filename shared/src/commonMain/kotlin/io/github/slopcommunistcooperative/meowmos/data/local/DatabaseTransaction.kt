package io.github.slopcommunistcooperative.meowmos.data.local

internal expect suspend fun <T> KubusDatabase.withKubusTransaction(block: suspend () -> T): T
