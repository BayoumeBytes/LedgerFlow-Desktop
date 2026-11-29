package org.bayoumebytes.ledgerflow.features.offline.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.core.offline.LocalInvoiceDraft
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.*
import org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.validInvoiceQuantity
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits
import kotlin.time.Clock

private data class DraftLine(val id: String = newIdempotencyKey(), val body: JsonObject)
private fun JsonObject.text(key: String, default: String = "") = (get(key) as? JsonPrimitive)?.contentOrNull ?: default

@Composable
internal fun LocalInvoiceDraftDialog(existing: LocalInvoiceDraft?, close: () -> Unit, save: (JsonObject) -> Unit, serverDraft: Boolean = false) {
    val coroutineScope = rememberCoroutineScope()
    val picker = remember { CustomerPicker(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), coroutineScope) }
    val customer by picker.state.collectAsStateWithLifecycle()
    val body = existing?.body ?: JsonObject(emptyMap())
    var currency by remember { mutableStateOf(body.text("currency", "USD")) }
    var due by remember { mutableStateOf(body.text("dueDate", Clock.System.now().toString().substringBefore('T'))) }
    var notes by remember { mutableStateOf(body.text("notes")) }
    var lines by remember { mutableStateOf((body["items"] as? JsonArray)?.map { DraftLine(body = it.jsonObject) } ?: listOf(DraftLine(body = buildJsonObject { put("description", ""); put("unit", "piece"); put("quantity", "1"); put("unitPrice", "") }))) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(picker) {
        body.text("customerId").takeIf { it.isNotBlank() }?.let { picker.select(CustomerDto(it, name = it)) }
        picker.ensureLoaded()
    }
    DisposableEffect(picker) { onDispose { picker.clear() } }
    fun changeLine(id: String, field: String, value: String) {
        lines = lines.map { if (it.id == id) it.copy(body = JsonObject(it.body + (field to JsonPrimitive(value)))) else it }
    }
    FormDialog(if (serverDraft) "Edit server draft" else "Local invoice draft", close, footer = {
        Button({
            val id = customer.selected?.id
            val valid = id != null && validDateRange(body.text("issueDate").ifBlank { due }, due) && lines.size in 1..100 && lines.all {
                validInvoiceQuantity(it.body.text("quantity")) && (it.body.text("productId").isNotEmpty() ||
                    it.body.text("description").isNotBlank() && paymentUnits(it.body.text("unitPrice"), currency) != null)
            }
            if (!valid) error = "Select a customer and enter valid dates, quantities and prices."
            else save(buildJsonObject {
                put("customerId", id); put("currency", currency); put("dueDate", due)
                if (!serverDraft && notes.isNotBlank()) put("notes", notes)
                put("items", JsonArray(lines.map { it.body }))
                body["issueDate"]?.let { put("issueDate", it) }
            })
        }) { Text(L(if (serverDraft) "Save draft" else "Save locally")) }
    }) {
        Badge(if (serverDraft) "DRAFT" else "LOCAL DRAFT")
        Text(L(if (serverDraft) "This edits a server draft using its current version. Notes cannot be changed here."
            else "Stored on this device for this account and company. It is not issued or paid."), color = Muted)
        CustomerSelector(state = customer, onOpen = picker::ensureLoaded, onSearch = picker::search,
            onSelect = picker::select, onLoadMore = picker::loadMore, onRetry = picker::retry)
        SelectField("Currency", currency, listOf("USD", "LBP"), { currency = listOf("USD", "LBP")[it] })
        Field("Due date · YYYY-MM-DD", due, { due = it })
        lines.forEach { line -> key(line.id) { Panel(Modifier.fillMaxWidth()) {
            if (line.body.text("productId").isNotEmpty()) InfoRow("Product", line.body.text("productId"))
            else {
                Field("Description", line.body.text("description"), { changeLine(line.id, "description", it) })
                Field("Unit", line.body.text("unit", "piece"), { changeLine(line.id, "unit", it) })
                Field("Unit price", line.body.text("unitPrice"), { changeLine(line.id, "unitPrice", it) })
            }
            Field("Quantity", line.body.text("quantity"), { changeLine(line.id, "quantity", it) })
            TextButton({ lines = lines.filterNot { it.id == line.id } }) { Text(L("Remove")) }
        } } }
        TextButton({ lines = lines + DraftLine(body = buildJsonObject { put("description", ""); put("unit", "piece"); put("quantity", "1"); put("unitPrice", "") }) }, enabled = lines.size < 100) { Text(L("Add line")) }
        if (!serverDraft) Field("Notes", notes, { notes = it }, single = false)
        ErrorText(error)
    }
}
