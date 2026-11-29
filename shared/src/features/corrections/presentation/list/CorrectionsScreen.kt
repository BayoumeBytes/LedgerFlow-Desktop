package org.bayoumebytes.ledgerflow.features.corrections.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote.CreditNoteDetailDialog
import org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote.CreditNoteEditorDialog
import org.bayoumebytes.ledgerflow.features.corrections.presentation.refund.RefundDetailDialog
import org.bayoumebytes.ledgerflow.features.corrections.presentation.refund.RefundEditorDialog

@Composable
fun CorrectionsRoute(refunds: Boolean, refreshRequest: Int, onChanged: () -> Unit) {
    val vm: CorrectionListViewModel = viewModel(key = "corrections-$refunds") {
        CorrectionListViewModel(CorrectionRepository(ApiClient.httpClient, ApiConfig.BASE_URL), refunds)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    var create by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    // Returning from other screens can follow an invoice issue, credit or refund; reload authoritative data.
    LaunchedEffect(vm, refreshRequest) { if (!state.loading) vm.refresh() }
    fun changed() { vm.refresh(); onChanged() }
    CorrectionsScreen(refunds, state, create = { create = true }, detail = { selected = it },
        filter = vm::filter, previous = vm::previous, next = vm::next, retry = vm::refresh)
    if (create) {
        if (refunds) RefundEditorDialog(close = { create = false }, onSaved = { create = false; changed() })
        else CreditNoteEditorDialog(close = { create = false }, onSaved = { create = false; changed() })
    }
    selected?.let { id ->
        if (refunds) RefundDetailDialog(id, close = { selected = null; vm.refresh() })
        else CreditNoteDetailDialog(id, close = { selected = null; vm.refresh() }, onChanged = ::changed)
    }
}

@Composable
private fun CorrectionsScreen(
    refunds: Boolean, state: CorrectionListState, create: () -> Unit, detail: (String) -> Unit,
    filter: (String, Boolean, String, String) -> Unit, previous: () -> Unit, next: () -> Unit, retry: () -> Unit,
) {
    val filters = rememberRecordListState()
    var from by remember { mutableStateOf(state.from) }
    var to by remember { mutableStateOf(state.to) }
    RecordListLayout(
        page = if (refunds) "Refunds" else "Credit notes",
        subtitle = if (refunds) "Record funds already returned from available receipt credit." else "Correct issued invoices and record eligible stock returns.",
        filters = filters, action = if (refunds) "Record refund" else "Create credit note", onAction = create,
        footerLabel = "Server records · Search filters the current page · 25 per page",
        filterBar = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!refunds) {
                    val statuses = listOf("All statuses", "DRAFT", "ISSUED")
                    SelectField("Status", state.status.ifEmpty { "All statuses" }, statuses,
                        { filter(if (it == 0) "" else statuses[it], state.returnsOnly, state.from, state.to) })
                    Row {
                        Checkbox(state.returnsOnly, { filter(state.status, it, state.from, state.to) })
                        Text(L("Issued stock returns only"), Modifier.padding(top = 12.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("From · YYYY-MM-DD", from, { from = it }, Modifier.weight(1f))
                    Field("To · YYYY-MM-DD", to, { to = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ filter(state.status, state.returnsOnly, from, to) }) { Text(L("Apply dates")) }
                    TextButton({ from = ""; to = ""; filter(state.status, state.returnsOnly, "", "") }) { Text(L("Clear dates")) }
                }
            }
        },
    ) {
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        ErrorText(state.error)
        if (state.error != null) TextButton(retry) { Text(L("Retry")) }
        val search = filters.search.trim()
        val rows = state.records?.data.orEmpty().filter {
            search.isEmpty() || listOfNotNull(it.creditNoteNumber, it.reference, it.id, it.invoiceId, it.reason).any { value -> value.contains(search, true) }
        }
        if (!state.loading) DataTable(
            listOf("Reference", "Date", if (refunds) "Payment" else "Invoice", "Amount", "Status", if (refunds) "Method" else "Stock return"),
            rows.map { row -> listOf(
                row.creditNoteNumber ?: row.reference ?: row.id,
                row.postedAt?.substringBefore('T').detailValue(),
                (if (refunds) row.paymentId else row.invoiceId).detailValue(),
                moneyOrMissing(row.amount, row.currency), row.status,
                if (refunds) org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel(row.paymentMethod) else L(if (row.hasReturn) "Yes" else "No"),
            ) }, { detail(rows[it].id) }, badges = setOf(4),
        )
        val pagination = state.records?.pagination
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(previous, enabled = !state.loading && state.page > 1) { Text(L("Previous")) }
            Text(L("Page") + " ${state.page} " + L("of") + " ${pagination?.totalPages?.coerceAtLeast(1) ?: 1}")
            TextButton(next, enabled = !state.loading && pagination?.hasNextPage == true) { Text(L("Next")) }
        }
    }
}
