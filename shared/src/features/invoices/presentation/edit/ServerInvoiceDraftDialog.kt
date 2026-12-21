package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.isCustomerArchivedConflict
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.*

private data class DraftActionState(val busy: Boolean = false, val error: String? = null, val completed: Boolean = false, val archivedConflict: Boolean = false)
private class ServerDraftPresenter(private val repository: InvoiceRepository, private val invoice: InvoiceDetailDto, private val scope: CoroutineScope) {
    private val mutable = MutableStateFlow(DraftActionState())
    val state = mutable.asStateFlow()
    fun save(body: JsonObject, onSaved: (Boolean) -> Unit) = action(false, onSaved) {
        val request = Json.decodeFromJsonElement<UpdateInvoiceDraftRequest>(JsonObject(body + ("version" to JsonPrimitive(invoice.version))))
        repository.updateDraft(invoice.id, request)
    }
    fun delete(onSaved: (Boolean) -> Unit) = action(true, onSaved) { repository.deleteDraft(invoice.id, invoice.version) }
    private fun action(deleted: Boolean, onSaved: (Boolean) -> Unit, block: suspend () -> Unit) {
        if (state.value.busy || state.value.completed) return
        mutable.value = DraftActionState(busy = true)
        scope.launch {
            try { block(); mutable.value = DraftActionState(completed = true); onSaved(deleted) } catch (e: CancellationException) { throw e } catch (e: Exception) {
                // The form stays open with its edits so the customer can be restored from it.
                if (e.isCustomerArchivedConflict()) { mutable.value = DraftActionState(archivedConflict = true); return@launch }
                val unconfirmed = "Draft update was not confirmed. Refresh the invoice and review its status before trying again."
                mutable.value = DraftActionState(error = if (e.isDefiniteRejection()) e.serverMessage(unconfirmed) else unconfirmed)
            }
        }
    }
}
@Composable
fun ServerInvoiceDraftDialog(invoice: InvoiceDetailDto, deleting: Boolean, close: () -> Unit, onSaved: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(invoice.id, invoice.version) { ServerDraftPresenter(InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL), invoice, scope) }
    val state by presenter.state.collectAsStateWithLifecycle()
    when {
        state.busy && deleting -> FormDialog("Server draft", close, dismissEnabled = false) { CircularProgressIndicator() }
        state.error != null -> FormDialog("Server draft", close) { ErrorText(state.error) }
        deleting -> FormDialog("Delete draft", close) {
            Text(L("Delete this server draft? Issued invoices cannot be deleted."))
            Button({ presenter.delete(onSaved) }) { Text(L("Confirm")) }
        }
        else -> {
            val body = remember(invoice) { buildJsonObject {
                put("customerId", invoice.customer?.id ?: "")
                put("currency", invoice.currency)
                invoice.dates?.issueDate?.let { put("issueDate", it) }
                invoice.dates?.dueDate?.let { put("dueDate", it) }
                put("items", JsonArray(invoice.items.map { item -> buildJsonObject {
                    item.productId?.let { put("productId", it) }
                    item.variantId?.let { put("variantId", it) }
                    item.colorCode?.let { put("colorCode", it) }; item.colorName?.let { put("colorName", it) }
                    item.description?.let { put("description", it) }; item.unit?.let { put("unit", it) }
                    item.quantity?.let { put("quantity", it) }; item.unitPrice?.let { put("unitPrice", it) }
                    if (item.fixedDiscountAmount != null) put("fixedDiscountAmount", item.fixedDiscountAmount)
                    else item.discountPercent?.let { put("discountPercent", it) }
                    item.taxPercent?.let { put("taxPercent", it) }
                } }))
            } }
            ServerInvoiceDraftForm(body, close, save = { presenter.save(it, onSaved) }, saving = state.busy, archivedConflict = state.archivedConflict)
        }
    }
}
