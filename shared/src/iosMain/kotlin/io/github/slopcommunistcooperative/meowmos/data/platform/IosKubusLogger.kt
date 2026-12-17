package io.github.slopcommunistcooperative.meowmos.data.platform

import platform.Foundation.NSLog

class IosKubusLogger : KubusLogger {
    override fun d(tag: String, message: String) {
        NSLog("[$tag] D: $message")
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        val suffix = throwable?.let { " | ${it.message ?: it}" }.orEmpty()
        NSLog("[$tag] W: $message$suffix")
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        val suffix = throwable?.let { " | ${it.message ?: it}" }.orEmpty()
        NSLog("[$tag] E: $message$suffix")
    }
}
