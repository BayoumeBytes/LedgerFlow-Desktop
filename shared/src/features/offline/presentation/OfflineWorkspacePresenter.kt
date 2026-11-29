package org.bayoumebytes.ledgerflow.features.offline.presentation

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.http.content.TextContent
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.core.offline.*
import kotlin.time.Clock

data class OfflineWorkspaceState(
    val drafts: List<LocalInvoiceDraft> = emptyList(), val operations: List<PendingOperation> = emptyList(),
    val busy: Boolean = false, val error: String? = null,
)
class OfflineWorkspacePresenter(
    private val database: OfflineDatabase, private val runtime: OfflineRuntime,
    private val journal: WriteJournal, private val client: HttpClient,
    private val scope: CacheScope, private val coroutineScope: CoroutineScope,
) {
    private val mutable = MutableStateFlow(OfflineWorkspaceState())
    val state = mutable.asStateFlow()
    fun load() { coroutineScope.launch {
        try {
            val snapshot = database.snapshot()
            if (runtime.state.value.scope == scope) mutable.value = mutable.value.copy(
                drafts = snapshot.drafts[scope.key].orEmpty().asReversed(), operations = snapshot.operations[scope.key].orEmpty().asReversed())
        } catch (e: CancellationException) { throw e } catch (_: Exception) {
            mutable.value = mutable.value.copy(error = "Could not read cached data. Saved records were not changed.")
        }
    } }
    fun save(id: String?, body: JsonObject, onSaved: () -> Unit) = action {
        check(runtime.state.value.scope == scope)
        val previous = database.snapshot().drafts[scope.key].orEmpty().find { it.id == id }
        val pending = database.snapshot().operations[scope.key].orEmpty().find { it.id == previous?.publicationKey }
        check(pending == null || pending.status == OperationStatus.REJECTED) { "Review the pending publication before editing this draft." }
        database.saveDraft(scope, LocalInvoiceDraft(id ?: newIdempotencyKey(), body, Clock.System.now().toString(), newIdempotencyKey()))
        onSaved()
    }
    fun delete(draft: LocalInvoiceDraft) = action {
        val pending = database.snapshot().operations[scope.key].orEmpty().find { it.id == draft.publicationKey }
        check(pending == null || pending.status == OperationStatus.REJECTED) { "Review the pending publication before deleting this draft." }
        database.deleteDraft(scope, draft.id)
    }
    fun publish(draft: LocalInvoiceDraft, onChanged: () -> Unit) = action {
        check(runtime.state.value.validated && runtime.state.value.scope == scope) { "Validate your session online before publishing." }
        val response = client.post("${scope.environment.trimEnd('/')}/invoices") {
            contentType(ContentType.Application.Json); header("Idempotency-Key", draft.publicationKey)
            setBody(TextContent(draft.body.toString(), ContentType.Application.Json))
        }
        response.requireApiSuccess("Could not publish draft. Review the pending operation.")
        database.deleteDraft(scope, draft.id)
        onChanged()
    }
    fun retry(operation: PendingOperation, onChanged: () -> Unit) = action {
        check(runtime.state.value.scope == scope && runtime.state.value.validated)
        check(operation.status == OperationStatus.PENDING && operation.idempotencyKey != null || operation.status == OperationStatus.READY && operation.idempotencyKey == null) { "Review the server state before retrying this operation." }
        val url = Url(scope.environment)
        val response = client.request("${url.protocol.name}://${url.host}:${url.port}${operation.path}") {
            method = HttpMethod(operation.method)
            if (operation.idempotencyKey != null) header("Idempotency-Key", operation.idempotencyKey)
            else attributes.put(ReviewedOperationId, operation.id)
            if (operation.body.isNotEmpty()) {
                contentType(ContentType.Application.Json); setBody(TextContent(operation.body, ContentType.Application.Json))
            }
        }
        response.requireApiSuccess("Pending operation was not confirmed.")
        onChanged()
    }
    fun reconcile(operation: PendingOperation) = action {
        check(runtime.state.value.scope == scope && runtime.state.value.validated)
        check(operation.method in listOf("PATCH", "DELETE"))
        val base = Url(scope.environment)
        val response = client.get("${base.protocol.name}://${base.host}:${base.port}${operation.path.substringBefore('?')}") {
            attributes.put(AuthoritativeRead, true)
        }
        if (response.status == HttpStatusCode.NotFound && operation.method == "DELETE") {
            journal.finish(scope, operation.id, OperationStatus.CONFIRMED, "", 204)
        } else {
            response.requireApiSuccess("Could not reconcile server state.")
            val current = response.body<JsonObject>()
            val expected = if (operation.method == "DELETE") {
                Url("${base.protocol.name}://${base.host}:${base.port}${operation.path}").parameters["version"]?.toIntOrNull()
            } else (Json.parseToJsonElement(operation.body).jsonObject["version"] as? JsonPrimitive)?.intOrNull
            val currentVersion = (current["version"] as? JsonPrimitive)?.intOrNull
            journal.review(scope, operation.id, current.toString(), ready = expected != null && currentVersion == expected)
        }
    }
    private fun action(block: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.value = mutable.value.copy(busy = true, error = null)
        coroutineScope.launch {
            try { block() } catch (e: CancellationException) { throw e } catch (e: Exception) { mutable.value = mutable.value.copy(error = e.message ?: "Could not update offline workspace.") } finally { mutable.value = mutable.value.copy(busy = false); load() }
        }
    }
}
