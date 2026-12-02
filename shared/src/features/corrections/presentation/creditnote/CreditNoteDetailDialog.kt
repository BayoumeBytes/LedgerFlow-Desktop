package org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository

@Composable
fun CreditNoteDetailDialog(id: String, close: () -> Unit, onChanged: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(id, scope) { CreditNoteDetailPresenter(CorrectionRepository(ApiClient.httpClient, ApiConfig.BASE_URL), id, scope) }
    val state by presenter.state.collectAsStateWithLifecycle()
    var edit by remember(id) { mutableStateOf(false) }
    LaunchedEffect(presenter) { presenter.load() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    val note = state.note
    if (edit && note != null) {
        CreditNoteEditorDialog(existing = note, close = { edit = false; presenter.load() },
            onSaved = { edit = false; presenter.load(); onChanged() })
        return
    }
    FormDialog("Credit note", close, dismissEnabled = !state.submitting) {
        if (state.loading || state.submitting) LinearProgressIndicator(Modifier.fillMaxWidth())
        ErrorText(state.error)
        if (state.blocked || (state.error != null && note == null))
            TextButton(presenter::load, enabled = !state.submitting) { Text(L("Retry")) }
        if (note != null) {
            Badge(note.status)
            Text(note.creditNoteNumber ?: note.id, style = MaterialTheme.typography.titleLarge.merge(LtrRecordTextStyle))
            InfoRow("Invoice", note.invoiceNumber)
            InfoRow("Reason code", note.reasonCode)
            InfoRow("Reason", note.reason)
            InfoRow("Date", note.issuedAt?.substringBefore('T').detailValue())
            InfoRow("Stock return", L(if (note.status == "ISSUED" && note.restock) "Yes" else "No"))
            DataTable(listOf("Description", "Quantity", "Unit price", "Amount"), note.items.map {
                listOf(it.description.detailValue(), it.quantity, moneyOrMissing(it.unitPrice, note.currency), moneyOrMissing(it.total, note.currency))
            }, null)
            if (note.totals != null) {
                Panel(Modifier.fillMaxWidth()) {
                    InfoRow("Subtotal", moneyOrMissing(note.totals.subtotal, note.currency))
                    InfoRow("Discount", moneyOrMissing(note.totals.discount, note.currency))
                    InfoRow("Tax", moneyOrMissing(note.totals.tax, note.currency))
                    InfoRow("Total", moneyOrMissing(note.totals.total, note.currency), true)
                }
            } else if (note.status == "DRAFT") {
                Text(L("Draft totals are calculated by the server when issued."), color = Muted)
            } else {
                Text(L("Totals were not provided by the server."), color = Muted)
            }
            if (note.status == "DRAFT") {
                if (note.reasonCode == "INCORRECT_QUANTITY")
                    Text(L("This legacy draft uses Incorrect quantity. Edit and save it as Product return / quantity incorrect to return stock when issued."), color = Muted)
                if (!state.blocked && state.confirmation == null) {
                    Action("Edit credit note", { edit = true }, false)
                    if (note.reasonCode in listOf("PRODUCT_RETURN", "INCORRECT_QUANTITY") && !note.restock)
                        Text(L("Edit and save this draft to enable its stock return before issuing."), color = Muted)
                    else Action("Issue credit note", { presenter.confirm("issue") })
                    TextButton({ presenter.confirm("delete") }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(L("Delete draft")) }
                } else if (!state.blocked && state.confirmation != null) Panel {
                    Text(L(if (state.confirmation == "delete") "Delete this draft credit note?" else "Issue this credit note? This may also return stock and cannot be undone."))
                    if (state.locked && !state.submitting) Text(L("Submission is locked for safe retry. Retry with the same values."))
                    Button({ presenter.submit(onChanged, close) }, enabled = !state.submitting) { Text(L("Confirm")) }
                    TextButton({ presenter.confirm(null) }, enabled = !state.submitting && !state.locked) { Text(L("Cancel")) }
                }
            }
        }
    }
}
