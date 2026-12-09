package io.github.slopcommunistcooperative.meowmos.data.platform

internal expect class PlatformLock()

internal expect inline fun <T> withPlatformLock(lock: PlatformLock, block: () -> T): T
