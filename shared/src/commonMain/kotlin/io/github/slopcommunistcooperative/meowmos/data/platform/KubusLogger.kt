package io.github.slopcommunistcooperative.meowmos.data.platform

/**
 * Minimal multiplatform logging abstraction so shared code does not depend on Timber or android.util.Log.
 */
interface KubusLogger {
    fun d(tag: String, message: String)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

object NoOpKubusLogger : KubusLogger {
    override fun d(tag: String, message: String) = Unit
    override fun w(tag: String, message: String, throwable: Throwable?) = Unit
    override fun e(tag: String, message: String, throwable: Throwable?) = Unit
}
