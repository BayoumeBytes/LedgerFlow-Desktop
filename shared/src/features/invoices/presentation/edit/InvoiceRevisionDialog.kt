package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.core.ui.ConfirmDialog
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.isCatalogPriceConflict

/** What the invoice form needs to know when it revises an issued invoice. */
internal data class RevisionContext(
    val invoiceNumber: String?,
    val customerName: String,
    val issueDate: String?,
    val serverError: String? = null,
    val priceConflict: Boolean = false,
)

internal const val REVISION_PRICE_HINT = "Correct the price of the new item, then save the revision again."

internal data class RevisionState(
    val busy: Boolean = false,
    val completed: Boolean = false,
    val error: String? = null,
    val priceConflict: Boolean = false,
)

internal class InvoiceRevisionPresenter(
    private val repository: InvoiceRepository,
    private val invoiceId: String,
    private val scope: CoroutineScope,
) {
    private val mutable = MutableStateFlow(RevisionState())
    val state = mutable.asStateFlow()
    private var key = newIdempotencyKey()
    private var sent: JsonObject? = null

    fun submit(body: JsonObject, onRevised: (String) -> Unit, onConflict: (String) -> Unit) {
        if (mutable.value.busy || mutable.value.completed) return
        // The key is only reused to retry the identical request.
        if (sent != null && sent != body) key = newIdempotencyKey()
        sent = body
        mutable.value = RevisionState(busy = true)
        scope.launch {
            try {
                val receipt = repository.reviseInvoice(invoiceId, body, key)
                mutable.value = RevisionState(completed = true)
                onRevised(receipt.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e.isDefiniteRejection()) {
                    key = newIdempotencyKey()
                    sent = null
                }
                val priceConflict = e.isCatalogPriceConflict()
                if (e is ApiHttpException && e.statusCode == 409 && !priceConflict) {
                    // The invoice may have changed or gained a credit note: reload it instead of retrying.
                    mutable.value = RevisionState(completed = true)
                    onConflict(e.serverMessage("This invoice changed and cannot be revised as shown. Review it and try again."))
                    return@launch
                }
                mutable.value = RevisionState(
                    error = e.serverMessage(
                        if (e.isDefiniteRejection()) "Could not revise invoice."
                        else "Revision was not confirmed. Retry with the same values, or reload the invoice.",
                    ),
                    priceConflict = priceConflict,
                )
            }
        }
    }
}

@Composable
internal fun InvoiceRevisionDialog(
    invoice: InvoiceDetailDto,
    close: () -> Unit,
    onRevised: (String) -> Unit,
    onConflict: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val presenter = remember(invoice.id, invoice.version) {
        InvoiceRevisionPresenter(InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL), invoice.id, scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<JsonObject?>(null) }
    val body = remember(invoice) {
        buildJsonObject {
            put("currency", JsonPrimitive(invoice.currency))
            invoice.dates?.dueDate?.let { put("dueDate", JsonPrimitive(it)) }
            invoice.notes?.let { put("notes", JsonPrimitive(it)) }
            put("items", invoice.revisionLines())
        }
    }
    ServerInvoiceDraftForm(
        body, close, saving = state.busy,
        save = { pending = JsonObject(mapOf("version" to JsonPrimitive(invoice.version)) + it) },
        revision = RevisionContext(
            invoice.invoiceNumber, invoice.customer?.name ?: "—", invoice.dates?.issueDate,
            state.error, state.priceConflict,
        ),
    )
    pending?.let { request ->
        ConfirmDialog(
            title = "Revise invoice",
            message = "The current invoice will be voided and replaced by a corrected copy with the same number and a -R suffix.",
            confirmLabel = "Confirm",
            onConfirm = { pending = null; presenter.submit(request, onRevised, onConflict) },
            onDismiss = { pending = null },
        )
    }
}
