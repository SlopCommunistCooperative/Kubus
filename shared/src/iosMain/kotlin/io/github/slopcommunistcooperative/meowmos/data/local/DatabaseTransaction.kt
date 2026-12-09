package io.github.slopcommunistcooperative.meowmos.data.local

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection

internal actual suspend fun <T> KubusDatabase.withKubusTransaction(block: suspend () -> T): T =
    useWriterConnection { transactor ->
        transactor.immediateTransaction {
            block()
        }
    }
