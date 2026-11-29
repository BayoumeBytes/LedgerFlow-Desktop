package org.bayoumebytes.ledgerflow.core.network

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

private val problemJson = Json { ignoreUnknownKeys = true }

open class ApiHttpException(
    val statusCode: Int,
    message: String,
    val problem: ApiProblemDto? = null,
    val retryAfterMillis: Long? = null,
) : IllegalStateException(message)

/** Keep the existing UI error message while making structured server errors available to callers. */
internal suspend fun HttpResponse.requireApiSuccess(message: String) {
    if (status.isSuccess()) return
    val problem = try {
        problemJson.decodeFromString<ApiProblemDto>(bodyAsText())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null // The deployed legacy server may return a different error envelope.
    }
    throw ApiHttpException(status.value, message, problem, retryAfterMillis(headers["Retry-After"]))
}
