package org.bayoumebytes.ledgerflow.features.payments.presentation.record

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel

@Composable
fun PaymentRecordDialog(
    close: () -> Unit, onSaved: (PaymentDetailDto) -> Unit,
    initialCustomer: CustomerDto? = null, initialInvoice: PayableInvoice? = null,
) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope, initialCustomer?.id, initialInvoice?.id) {
        PaymentRecordPresenter(
            PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            scope, initialCustomer, initialInvoice,
        )
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val picker by presenter.picker.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.start() }

    FormDialog("Record payment", close, dismissEnabled = !state.saving) {
        if (initialInvoice != null || state.locked) {
            InfoRow("Customer", picker.selected?.name.detailValue())
            InfoRow("Invoice", state.invoice?.number.detailValue())
        } else {
            CustomerSelector(
                enabled = true, state = picker, onOpen = presenter.picker::ensureLoaded,
                onSearch = presenter::searchCustomer, onSelect = presenter::selectCustomer,
                onLoadMore = presenter.picker::loadMore, onRetry = presenter.picker::retry,
            )
            when {
                state.invoicesLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                state.invoiceError != null -> {
                    ErrorText(state.invoiceError)
                    TextButton(presenter::reloadInvoices) { Text(L("Retry")) }
                }
                state.invoices.isNotEmpty() -> SelectField(
                    "Invoice", state.invoice?.number ?: "Select an invoice",
                    state.invoices.map { it.number + " · " + moneyOrMissing(it.amountDue, it.currency) },
                    presenter::selectInvoice,
                )
                picker.selected != null -> Text(L("This customer has no outstanding posted invoices."), color = Muted)
            }
        }
        state.invoice?.let { invoice ->
            InfoRow("Remaining invoice balance", moneyOrMissing(invoice.amountDue, invoice.currency), true)
            val amountError = state.amountError.takeIf { state.amount.isNotBlank() }
            OutlinedTextField(
                state.amount, { presenter.update(state.copy(amount = it)) },
                label = { Text(L("Amount") + " · " + invoice.currency) },
                modifier = Modifier.fillMaxWidth(), enabled = !state.locked, singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { error -> { Text(L(error)) } },
            )
            val methods = listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")
            if (state.locked) InfoRow("Method", L(paymentMethodLabel(state.method)))
            else SelectField("Method", paymentMethodLabel(state.method), methods.map(::paymentMethodLabel), { presenter.update(state.copy(method = methods[it])) })
            OutlinedTextField(
                state.reference, { presenter.update(state.copy(reference = it)) },
                label = { Text(L("Reference")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked,
            )
            OutlinedTextField(
                state.notes, { presenter.update(state.copy(notes = it)) },
                label = { Text(L("Notes")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked,
            )
        }
        ErrorText(state.error)
        if (state.locked && !state.saving) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        Action("Record payment", { presenter.save(onSaved) }, enabled = !state.saving && state.amountError == null)
    }
}
