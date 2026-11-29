package io.github.slopcommunistcooperative.meowmos.data.constant

import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.ext.string

class KubusException(string: String) : Exception(string) {
    companion object {
        val notLogin = KubusException("NOT_LOGIN")
        val invalidAccessToken = KubusException("INVALID_ACCESS_TOKEN")
        val accessTokenInvalid = KubusException("ACCESS_TOKEN_INVALID")
        val invalidParameter = KubusException("INVALID_PARAMETER")
        val invalidServer = KubusException("INVALID_SERVER")
    }

    override fun getLocalizedMessage(): String? {
        return when (this) {
            invalidAccessToken -> R.string.invalid_access_token.string
            accessTokenInvalid -> R.string.access_token_invalid_relogin.string
            invalidServer -> R.string.invalid_server.string
            else -> {
                super.getLocalizedMessage()
            }
        }
    }
}
