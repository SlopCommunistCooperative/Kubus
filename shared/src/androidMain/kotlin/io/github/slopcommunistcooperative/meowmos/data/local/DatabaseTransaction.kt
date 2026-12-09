package io.github.slopcommunistcooperative.meowmos.data.local

import androidx.room.withTransaction

internal actual suspend fun <T> KubusDatabase.withKubusTransaction(block: suspend () -> T): T =
    withTransaction(block)
