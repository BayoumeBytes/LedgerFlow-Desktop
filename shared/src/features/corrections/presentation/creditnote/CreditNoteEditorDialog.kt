package org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.data.dto.CreditNoteDetailDto
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.*
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto

@Composable
fun CreditNoteEditorDialog(
    close: () -> Unit, onSaved: () -> Unit,
    initialInvoice: InvoiceDetailDto? = null, existing: CreditNoteDetailDto? = null,
) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope, initialInvoice?.id, existing?.id) {
        CreditNoteEditorPresenter(CorrectionRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope, initialInvoice, existing)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.start() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    CreditNoteEditorScreen(state, existing != null, initialInvoice == null && existing == null,
        close, presenter::search, presenter::retry, { presenter.loadInvoices(more = true) },
        presenter::selectInvoice, presenter::reasonCode, presenter::reason,
        presenter::quantity, { presenter.save(onSaved) })
}

@Composable
private fun CreditNoteEditorScreen(
    state: CreditNoteEditorState, editing: Boolean, selectInvoice: Boolean,
    close: () -> Unit, search: (String) -> Unit, reload: () -> Unit, more: () -> Unit,
    select: (String) -> Unit, reasonCode: (Int) -> Unit, reason: (String) -> Unit,
    quantity: (String, String) -> Unit, save: () -> Unit,
) {
    val editable = !state.submitting && !state.locked && !state.stale
    FormDialog(if (editing) "Edit credit note" else "Create credit note", close,
        dismissEnabled = !state.submitting && (!state.locked || state.stale),
        footer = { Button(save, enabled = !state.submitting && !state.stale && state.invoice != null && !state.completed) { Text(L("Save draft")) } },
    ) {
        Text(L("Select original invoice lines. The server calculates credit totals when issued."), color = Muted)
        if (selectInvoice) InvoicePicker(state, editable, search, reload, more, select)
        val invoice = state.invoice
        if (state.loadingInvoice || state.submitting) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (invoice != null) {
            InfoRow("Invoice", invoice.invoiceNumber ?: invoice.id)
            InfoRow("Customer", invoice.customer?.name.detailValue())
            if (editable) SelectField("Reason", creditReasonLabels[creditReasonCodes.indexOf(state.reasonCode).coerceAtLeast(0)], creditReasonLabels, reasonCode)
            else InfoRow("Reason", L(creditReasonLabels[creditReasonCodes.indexOf(state.reasonCode).coerceAtLeast(0)]))
            OutlinedTextField(state.reason, reason, enabled = editable, label = { Text(L("Reason")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Text(L(if (state.restock)
                "Returned sellable items are added back to stock when this credit note is issued."
                else "Only Product return changes stock. For goods coming back, choose Product return and explain why in Reason."), color = Muted)
            Text(L("Quantity preview covers this note only. Earlier credits are checked by the server."), color = Muted)
            invoice.items.forEach { line ->
                val id = line.id
                key(id ?: line.position) { Panel(Modifier.fillMaxWidth()) {
                    Text(line.description.detailValue(), style = MaterialTheme.typography.titleSmall.merge(RecordTextStyle))
                    InfoRow("Original quantity", line.quantity.detailValue())
                    if (id != null) {
                        val entered = state.quantities[id].orEmpty()
                        OutlinedTextField(entered, { quantity(id, it) },
                            enabled = editable, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = if (state.restock) KeyboardType.Number else KeyboardType.Decimal),
                            label = { Text(L(if (state.restock) "Quantity returned" else "Quantity to credit")) },
                            placeholder = { Text(L("e.g. 2")) },
                            supportingText = { Text(L(if (state.restock)
                                "Enter how many items came back, not how many are left."
                                else "Enter how many units to credit, not how many are left.")) },
                            modifier = Modifier.fillMaxWidth())
                        val remaining = remainingOriginalQuantity(line.quantity, entered)
                        if (remaining != null) {
                            InfoRow("Remaining from original quantity", remaining)
                            Text("${line.quantity} − ${entered.trim().ifBlank { "0" }} = $remaining", style = LtrRecordTextStyle, color = Muted)
                        }
                    } else Text(L("Original line ID is missing. This line cannot be credited."), color = MaterialTheme.colorScheme.error)
                } }
            }
        }
        ErrorText(state.error)
        if (state.error != null && state.invoice == null && !state.loadingInvoice)
            TextButton(reload) { Text(L("Retry")) }
        if (state.locked && !state.submitting && !state.stale)
            Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoicePicker(
    state: CreditNoteEditorState, enabled: Boolean, search: (String) -> Unit,
    reload: () -> Unit, more: () -> Unit, select: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, { expanded = it && enabled }) {
        OutlinedTextField(state.invoiceSearch, { search(it); expanded = true }, enabled = enabled,
            label = { Text(L("Search issued invoices by number")) }, singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable))
        ExposedDropdownMenu(expanded, { expanded = false }, Modifier.heightIn(max = 340.dp)) {
            state.invoices.forEach { invoice -> key(invoice.id) {
                DropdownMenuItem(text = { Text((invoice.invoiceNumber ?: invoice.id) + " · " + invoice.customerName, style = RecordTextStyle) },
                    onClick = { select(invoice.id); expanded = false })
            } }
            if (state.loading) DropdownMenuItem(text = { Text(L("Loading")) }, onClick = {}, enabled = false)
            else if (state.error != null) DropdownMenuItem(text = { Text(L("Retry")) }, onClick = reload)
            else if (state.pagination?.hasNextPage == true) DropdownMenuItem(text = { Text(L("Load more invoices")) }, onClick = more)
            else if (state.invoices.isEmpty()) DropdownMenuItem(text = { Text(L("No invoices found.")) }, onClick = {}, enabled = false)
        }
    }
}
