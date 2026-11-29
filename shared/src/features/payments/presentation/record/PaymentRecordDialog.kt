package org.bayoumebytes.ledgerflow.features.payments.presentation.record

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
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.customerValue
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel

@Composable
fun PaymentRecordDialog(close: () -> Unit, onSaved: (PaymentDetailDto) -> Unit, initialCustomer: CustomerDto? = null, existing: PaymentDetailDto? = null) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope, existing?.id, initialCustomer?.id) { PaymentRecordPresenter(PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL), CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope, existing, initialCustomer) }
    val state by presenter.state.collectAsStateWithLifecycle()
    val picker by presenter.picker.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.start() }
    FormDialog(if (existing == null) "Record payment" else "Allocate payment", close, dismissEnabled = !state.saving) {
        if (existing == null) {
            CustomerSelector(enabled = !state.locked, state = picker, onOpen = presenter.picker::ensureLoaded, onSearch = presenter::searchCustomer, onSelect = presenter::selectCustomer, onLoadMore = presenter.picker::loadMore, onRetry = presenter.picker::retry)
            if (state.locked) InfoRow("Currency", state.currency)
            else SelectField("Currency", state.currency, listOf("USD", "LBP"), { presenter.currency(listOf("USD", "LBP")[it]) })
            OutlinedTextField(state.amount, { presenter.update(state.copy(amount = it)) }, label = { Text(L("Amount")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked, singleLine = true)
            val methods = listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")
            if (state.locked) InfoRow("Method", L(paymentMethodLabel(state.method)))
            else SelectField("Method", paymentMethodLabel(state.method), methods.map(::paymentMethodLabel), { presenter.update(state.copy(method = methods[it])) })
            FieldOrLocked("Reference", state.reference, !state.locked) { presenter.update(state.copy(reference = it)) }
            FieldOrLocked("Notes", state.notes, !state.locked) { presenter.update(state.copy(notes = it)) }
        } else {
            InfoRow("Customer", picker.selected?.name.customerValue())
            InfoRow("Available credit", moneyOrMissing(existing.unallocatedAmount, existing.currency), true)
        }
        InfoRow(if (existing == null) "Customer balance before payment" else "Current balance · الرصيد الحالي", state.balance?.let { balanceOrZero(it.summary?.netBalance, it.accountingCurrency) } ?: "—")
        SectionLabel("Invoice allocations")
        Text(L(if (existing == null) "Leave allocations empty to keep the receipt as customer credit. Allocations here use the receipt currency." else "Choose invoices to apply this receipt's available credit."), color = Muted)
        when {
            state.invoicesLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.invoiceError != null -> { ErrorText(state.invoiceError); TextButton(presenter::reloadInvoices, enabled = !state.locked) { Text(L("Retry")) } }
            !state.locked && state.invoices.isNotEmpty() -> SelectField("Invoice", "Select an invoice", state.invoices.map { (it.invoiceNumber ?: it.id) + " · " + moneyOrMissing(it.amountDue, it.currency) }, presenter::addInvoice)
            state.invoices.isEmpty() -> Text(L("No eligible invoices in this currency."), color = Muted)
        }
        state.allocations.forEach { row -> key(row.invoice.id) {
            Panel(Modifier.fillMaxWidth()) {
                Row {
                    Text(row.invoice.invoiceNumber ?: row.invoice.id, modifier = Modifier.weight(1f), style = LtrRecordTextStyle)
                    TextButton({ presenter.remove(row.invoice.id) }, enabled = !state.locked) { Text(L("Remove")) }
                }
                InfoRow("Invoice total", moneyOrMissing(row.invoice.total, row.invoice.currency))
                InfoRow("Remaining invoice balance", moneyOrMissing(row.invoice.amountDue, row.invoice.currency))
                OutlinedTextField(row.amount, { presenter.allocationAmount(row.invoice.id, it) }, label = { Text(L("Allocation amount")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked, singleLine = true)
            }
        } }
        ErrorText(state.error)
        if (state.locked && !state.saving && !state.blocked) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        Action(if (existing == null) "Record payment" else "Allocate payment", { presenter.save(onSaved) }, enabled = !state.saving && !state.blocked)
        Text(L("Recording only. No payment processing or bank connection."), color = Muted)
    }
}

@Composable
private fun FieldOrLocked(label: String, value: String, enabled: Boolean, change: (String) -> Unit) {
    OutlinedTextField(value, change, label = { Text(L(label)) }, modifier = Modifier.fillMaxWidth(), enabled = enabled)
}
