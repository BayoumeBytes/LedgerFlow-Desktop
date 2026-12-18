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

/** The server's own problem text, shown verbatim; [fallback] covers network and decoding failures. */
internal fun Throwable.serverMessage(fallback: String): String =
    (this as? ApiHttpException)?.problem?.userMessage() ?: fallback

/** A 4xx answer: the write was definitely refused, so a corrected retry needs a new idempotency key. */
internal fun Throwable.isDefiniteRejection(): Boolean = this is ApiHttpException && statusCode in 400..499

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
