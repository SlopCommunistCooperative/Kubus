package io.github.slopcommunistcooperative.meowmos.ext

import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.constant.KubusException
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult

fun <T> ApiResult<T>.getErrorMessage(): String = when (this) {
    is ApiResult.Success -> ""
    is ApiResult.Failure.Error -> message
    is ApiResult.Failure.Exception -> {
        val throwable = this.throwable
        if (throwable is KubusException) {
            when (throwable.code) {
                KubusException.Code.INVALID_ACCESS_TOKEN -> R.string.invalid_access_token.string
                KubusException.Code.ACCESS_TOKEN_INVALID -> R.string.access_token_invalid_relogin.string
                KubusException.Code.INVALID_SERVER -> R.string.invalid_server.string
                else -> throwable.localizedMessage ?: throwable.message ?: throwable.toString()
            }
        } else {
            throwable.localizedMessage ?: throwable.message ?: throwable.toString()
        }
    }
}

suspend inline fun <T> ApiResult<T>.suspendOnErrorMessage(
    crossinline block: suspend (message: String) -> Unit,
): ApiResult<T> {
    if (this is ApiResult.Failure) {
        block(getErrorMessage())
    }
    return this
}

suspend inline fun <T> ApiResult<T>.suspendOnNotLogin(
    crossinline block: suspend ApiResult.Failure.() -> Unit,
): ApiResult<T> {
    if (this is ApiResult.Failure.Exception && this.throwable == KubusException.notLogin) {
        block(this)
    } else if (this is ApiResult.Failure.Error && this.statusCode == ApiResult.HTTP_UNAUTHORIZED) {
        block(this)
    }
    return this
}
