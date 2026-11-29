@file:OptIn(io.ktor.utils.io.InternalAPI::class)
package org.bayoumebytes.ledgerflow.core.offline

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import io.ktor.util.AttributeKey
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import kotlinx.coroutines.CancellationException
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.core.network.retryAfterMillis
import io.ktor.util.date.getTimeMillis

val AuthoritativeRead = AttributeKey<Boolean>("ledger-authoritative-read")
/** Local-only onboarding request. Uses the same cookie client, before a company scope exists. */
internal val CompanySetupRequest = AttributeKey<Boolean>("ledger-company-setup")
/** Local-only authorization to retry an unkeyed write after reading an unchanged server version. */
val ReviewedOperationId = AttributeKey<String>("ledger-reviewed-operation-id")

/** A decorator on the existing platform engine, so all repositories share one cache/session policy. */
class OfflineHttpEngine(
    private val delegate: HttpClientEngine, private val database: OfflineDatabase,
    private val runtime: OfflineRuntime, private val journal: WriteJournal,
    private val base: Url,
) : HttpClientEngine by delegate {
    private val authPath = base.encodedPath.trimEnd('/') + "/auth/"
    // Delegating install would bind Ktor's pipeline to the underlying engine and bypass this decorator.
    override fun install(client: io.ktor.client.HttpClient) { super<HttpClientEngine>.install(client) }
    override suspend fun execute(data: HttpRequestData): HttpResponseData {
        require(data.url.protocol == base.protocol && data.url.host == base.host && data.url.port == base.port) { "Cross-origin API request refused" }
        if (data.url.encodedPath.startsWith(authPath)) return delegate.execute(data)
        if (data.attributes.getOrNull(CompanySetupRequest) == true) {
            require(data.url.encodedPath == base.encodedPath.trimEnd('/') + "/companies" && data.method == HttpMethod.Post && data.url.encodedQuery.isEmpty())
            return delegate.execute(data)
        }
        val connection = runtime.state.value
        val scope = connection.scope ?: throw SessionChangedException()
        val authoritative = data.attributes.getOrNull(AuthoritativeRead) == true || data.url.encodedPath.contains("/sync/")
        val read = data.method == HttpMethod.Get
        if (!read) {
            check(connection.role != "VIEWER") { "Your company role is read only. Local drafts can still be saved." }
            check(connection.validated && !connection.offline) { "Go online and validate your session before posting. Save an offline draft instead." }
            return journal.serialize { write(data, scope, connection.epoch) }
        }
        if (!connection.validated && authoritative) throw OfflineUnavailableException()
        if (connection.offline && !authoritative) return cached(data, scope, connection.epoch)
        val requestCursor = if (authoritative) null else database.partition(scope).cursor
        val response = try { delegate.execute(data) } catch (e: CancellationException) { throw e } catch (e: Exception) {
            if (!runtime.unchanged(scope, connection.epoch)) throw SessionChangedException()
            runtime.offline()
            if (authoritative) throw e
            return cached(data, scope, connection.epoch)
        }
        if (!runtime.unchanged(scope, connection.epoch)) throw SessionChangedException()
        if (response.statusCode.value in listOf(401, 403)) { runtime.failed(response.statusCode.value); return response }
        if (authoritative) return response
        if (response.statusCode.value >= 500) {
            (response.body as? ByteReadChannel)?.cancel(null)
            runtime.offline()
            return cached(data, scope, connection.epoch)
        }
        if (!response.statusCode.isSuccess()) return response
        val bytes = (response.body as ByteReadChannel).readRemaining().readByteArray()
        val path = data.url.encodedPath + data.url.encodedQuery.takeIf { it.isNotEmpty() }?.let { "?$it" }.orEmpty()
        database.cacheResponse(scope, path, bytes.decodeToString(),
            allowed = { runtime.unchanged(scope, connection.epoch) }, expectedCursor = requestCursor)
        if (!runtime.unchanged(scope, connection.epoch)) throw SessionChangedException()
        return response.replaceBody(bytes)
    }
    private suspend fun cached(data: HttpRequestData, scope: CacheScope, epoch: Long): HttpResponseData {
        val body = database.partition(scope).cachedRead(data.url, base.encodedPath) ?: throw OfflineUnavailableException()
        if (!runtime.unchanged(scope, epoch)) throw SessionChangedException()
        return HttpResponseData(HttpStatusCode.OK, GMTDate(), headersOf(HttpHeaders.ContentType, "application/json"), HttpProtocolVersion.HTTP_1_1, ByteReadChannel(body.encodeToByteArray()), kotlin.coroutines.coroutineContext)
    }
    private suspend fun write(data: HttpRequestData, scope: CacheScope, epoch: Long): HttpResponseData {
        if (!runtime.unchanged(scope, epoch) || !runtime.state.value.validated) throw SessionChangedException()
        val key = data.headers["Idempotency-Key"]
        val relative = data.url.encodedPath.removePrefix(base.encodedPath.trimEnd('/')).trim('/')
        if (data.method == HttpMethod.Post && relative.substringBefore('/') in setOf("invoices", "payments", "credit-notes", "refunds", "inventory")) {
            require(!key.isNullOrBlank()) { "A persisted idempotency key is required for this financial operation." }
        }
        val body = when (val content = data.body) {
            is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
            is OutgoingContent.NoContent -> ""
            else -> error("Only serialized JSON requests can be durably submitted")
        }
        val path = data.url.encodedPath + data.url.encodedQuery.takeIf { it.isNotEmpty() }?.let { "?$it" }.orEmpty()
        val reviewedId = data.attributes.getOrNull(ReviewedOperationId)
        val original = PendingOperation(key ?: reviewedId ?: newIdempotencyKey(), data.method.value, path, body, key)
        val operation = journal.prepare(scope, original)
        if (operation.status == OperationStatus.CONFIRMED) return HttpResponseData(
            HttpStatusCode.fromValue(operation.responseStatus ?: 200), GMTDate(), headersOf(HttpHeaders.ContentType, "application/json"),
            HttpProtocolVersion.HTTP_1_1, ByteReadChannel(operation.response.orEmpty().encodeToByteArray()), kotlin.coroutines.coroutineContext)
        check((operation.retryAt ?: 0) <= getTimeMillis()) { "Server rate limit: wait before retrying this operation." }
        if (reviewedId != null) {
            check(key == null && operation.status == OperationStatus.READY) { "Read the current server version before retrying this operation." }
            journal.finish(scope, operation.id, OperationStatus.PENDING, operation.response, operation.responseStatus)
        } else check(operation.status == OperationStatus.PENDING) { "This operation requires review before retrying." }
        val response = try { delegate.execute(data) } catch (e: CancellationException) { throw e } catch (e: Exception) {
            if (key == null) journal.review(scope, operation.id, "Ambiguous result. Read current server state before retrying.")
            if (runtime.unchanged(scope, epoch)) runtime.offline()
            throw e
        }
        val rejectedSession = response.statusCode.value in listOf(401, 403)
        if (rejectedSession) runtime.failed(response.statusCode.value)
        val bytes = try {
            (response.body as ByteReadChannel).readRemaining().readByteArray()
        } catch (e: Exception) {
            if (rejectedSession) kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                journal.finish(scope, operation.id, OperationStatus.REJECTED, null, response.statusCode.value)
            }
            if (e !is CancellationException && runtime.unchanged(scope, epoch)) runtime.offline()
            throw e
        }
        val status = when {
            response.statusCode.isSuccess() -> OperationStatus.CONFIRMED
            response.statusCode.value == 409 || key == null && response.statusCode.value >= 500 -> OperationStatus.REVIEW
            response.statusCode.value in 400..499 && response.statusCode.value != 429 -> OperationStatus.REJECTED
            else -> OperationStatus.PENDING
        }
        journal.finish(scope, operation.id, status, bytes.decodeToString(), response.statusCode.value,
            if (response.statusCode.value == 429) retryAfterMillis(response.headers["Retry-After"])?.let { val now = getTimeMillis(); now + it.coerceAtMost(Long.MAX_VALUE - now) } else null)
        if (response.statusCode.isSuccess()) {
            database.update { snapshot ->
                if (!runtime.unchanged(scope, epoch)) return@update snapshot
                val old = snapshot.partitions[scope.key] ?: return@update snapshot
                snapshot.copy(partitions = snapshot.partitions + (scope.key to old.copy(responses = emptyMap())))
            }
        }
        if (!runtime.unchanged(scope, epoch) && response.statusCode.value !in listOf(401, 403)) throw SessionChangedException()
        return response.replaceBody(bytes)
    }
    private fun HttpResponseData.replaceBody(bytes: ByteArray) = HttpResponseData(statusCode, requestTime, headers, version, ByteReadChannel(bytes), callContext)
}
