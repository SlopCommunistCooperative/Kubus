package io.github.slopcommunistcooperative.meowmos.data.constant

class KubusException(
    message: String,
    val code: Code? = null,
) : Exception(message) {
    enum class Code {
        NOT_LOGIN,
        INVALID_ACCESS_TOKEN,
        ACCESS_TOKEN_INVALID,
        INVALID_PARAMETER,
        INVALID_SERVER,
    }

    companion object {
        val notLogin = KubusException("NOT_LOGIN", Code.NOT_LOGIN)
        val invalidAccessToken = KubusException("INVALID_ACCESS_TOKEN", Code.INVALID_ACCESS_TOKEN)
        val accessTokenInvalid = KubusException("ACCESS_TOKEN_INVALID", Code.ACCESS_TOKEN_INVALID)
        val invalidParameter = KubusException("INVALID_PARAMETER", Code.INVALID_PARAMETER)
        val invalidServer = KubusException("INVALID_SERVER", Code.INVALID_SERVER)
    }
}
