package io.github.slopcommunistcooperative.meowmos.data.api

import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import io.github.slopcommunistcooperative.meowmos.data.model.ErrorMessage
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

@PublishedApi
internal val errorJson = Json { ignoreUnknownKeys = true }

internal suspend inline fun <reified T> safeKtorCall(crossinline call: suspend () -> HttpResponse): ApiResult<T> {
    return try {
        call().toApiResult()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        ApiResult.Failure.Exception(e)
    }
}

@Suppress("UNCHECKED_CAST")
internal suspend inline fun <reified T> HttpResponse.toApiResult(): ApiResult<T> {
    if (status.isSuccess()) {
        if (T::class == Unit::class) {
            return ApiResult.Success(Unit as T)
        }
        return ApiResult.Success(body<T>())
    }
    val rawBody = try {
        bodyAsText()
    } catch (_: Throwable) {
        null
    }
    val parsedMessage = rawBody?.takeIf { it.isNotBlank() }?.let { raw ->
        try {
            errorJson.decodeFromString<ErrorMessage>(raw).message
        } catch (_: Throwable) {
            null
        }
    }
    val message = parsedMessage
        ?: rawBody?.takeIf { it.isNotBlank() }
        ?: status.description.takeIf { it.isNotBlank() }
        ?: "HTTP ${status.value}"
    return ApiResult.Failure.Error(
        statusCode = status.value,
        message = message,
        rawBody = rawBody,
    )
}
