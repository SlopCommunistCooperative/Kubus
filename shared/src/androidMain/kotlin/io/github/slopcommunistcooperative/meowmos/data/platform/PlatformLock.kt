package io.github.slopcommunistcooperative.meowmos.data.platform

internal actual class PlatformLock actual constructor()

internal actual inline fun <T> withPlatformLock(lock: PlatformLock, block: () -> T): T =
    kotlin.synchronized(lock, block)
