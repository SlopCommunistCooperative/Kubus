package io.github.slopcommunistcooperative.meowmos.data.platform

import platform.Foundation.NSRecursiveLock

internal actual class PlatformLock actual constructor() {
    val delegate = NSRecursiveLock()
}

internal actual inline fun <T> withPlatformLock(lock: PlatformLock, block: () -> T): T {
    lock.delegate.lock()
    return try {
        block()
    } finally {
        lock.delegate.unlock()
    }
}
