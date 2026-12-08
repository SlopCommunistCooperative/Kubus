package io.github.slopcommunistcooperative.meowmos.data.api

import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.data.model.ErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.Response
import timber.log.Timber

private val errorJson = Json { ignoreUnknownKeys = true }

suspend inline fun <T> safeApiCall(crossinline call: suspend () -> Response<T>): ApiResult<T> {
    return try {
        call().toApiResult()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        ApiResult.Failure.Exception(e)
    }
}

@Suppress("UNCHECKED_CAST")
fun <T> Response<T>.toApiResult(): ApiResult<T> {
    if (isSuccessful) {
        val body = body()
        if (body != null) {
            return ApiResult.Success(body)
        }
        return ApiResult.Success(Unit as T)
    }
    val rawBody = try {
        errorBody()?.string()
    } catch (e: Throwable) {
        Timber.d(e)
        null
    }
    val parsedMessage = rawBody?.takeIf { it.isNotBlank() }?.let { raw ->
        try {
            errorJson.decodeFromString<ErrorMessage>(raw).message
        } catch (e: Throwable) {
            Timber.d(e)
            null
        }
    }
    val message = parsedMessage
        ?: rawBody?.takeIf { it.isNotBlank() }
        ?: message().takeIf { it.isNotBlank() }
        ?: "HTTP ${code()}"
    return ApiResult.Failure.Error(
        statusCode = code(),
        message = message,
        rawBody = rawBody,
    )
}
