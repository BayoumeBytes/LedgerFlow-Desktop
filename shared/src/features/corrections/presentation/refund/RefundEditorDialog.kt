package org.bayoumebytes.ledgerflow.features.corrections.presentation.refund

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
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel

@Composable
fun RefundEditorDialog(close: () -> Unit, onSaved: () -> Unit, initialPayment: PaymentDetailDto? = null) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope, initialPayment?.id) {
        RefundEditorPresenter(CorrectionRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL), CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope, initialPayment)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val customer by presenter.customerPicker.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.start() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    val editable = !state.submitting && !state.locked && !state.completed
    FormDialog("Record refund", close, dismissEnabled = !state.submitting && !state.locked,
        footer = { Button({ presenter.save(onSaved) }, enabled = !state.submitting && !state.completed && state.payment != null) { Text(L("Record refund")) } },
    ) {
        Text(L("Record money already returned to the customer. This does not send money."), color = Muted)
        if (initialPayment == null) {
            CustomerSelector(editable, customer, presenter.customerPicker::ensureLoaded, presenter::searchCustomer,
                presenter::selectCustomer, presenter.customerPicker::loadMore, presenter.customerPicker::retry)
            if (customer.selected != null) ReceiptPicker(state, editable, presenter::selectPayment,
                { presenter.loadPayments(more = true) }, { presenter.loadPayments() })
        }
        if (state.loadingPayment || state.submitting) LinearProgressIndicator(Modifier.fillMaxWidth())
        val payment = state.payment
        if (payment != null) {
            InfoRow("Payment", payment.reference ?: payment.id)
            InfoRow("Available credit", moneyOrMissing(payment.unallocatedAmount, payment.currency), true)
            InfoRow("Currency", payment.currency)
            OutlinedTextField(state.amount, presenter::amount, enabled = editable, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (payment.currency == "LBP") KeyboardType.Number else KeyboardType.Decimal),
                label = { Text(L("Amount")) }, modifier = Modifier.fillMaxWidth())
            val methods = listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")
            if (editable) SelectField("Method", paymentMethodLabel(state.method), methods.map { paymentMethodLabel(it) }, { presenter.method(methods[it]) })
            else InfoRow("Method", paymentMethodLabel(state.method))
            OutlinedTextField(state.reference, presenter::reference, enabled = editable, singleLine = true,
                label = { Text(L("Reference")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(state.reason, presenter::reason, enabled = editable, minLines = 2,
                label = { Text(L("Reason")) }, modifier = Modifier.fillMaxWidth())
        }
        ErrorText(state.error)
        if (initialPayment != null && payment == null && !state.loadingPayment)
            TextButton(presenter::start) { Text(L("Retry")) }
        if (state.locked && !state.submitting) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
    }
}

@Composable
private fun ReceiptPicker(state: RefundEditorState, enabled: Boolean, select: (String) -> Unit, more: () -> Unit, retry: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(L("Select a receipt with available credit")) }
        DropdownMenu(expanded && enabled, { expanded = false }, Modifier.heightIn(max = 340.dp)) {
            state.payments.forEach { payment -> key(payment.id) {
                DropdownMenuItem(text = { Text(L(payment.reference ?: payment.id) + " · " + moneyOrMissing(payment.unallocatedAmount, payment.currency), style = RecordTextStyle) },
                    onClick = { expanded = false; select(payment.id) })
            } }
            if (state.loading) DropdownMenuItem(text = { Text(L("Loading")) }, onClick = {}, enabled = false)
            else if (state.error != null) DropdownMenuItem(text = { Text(L("Retry")) }, onClick = retry)
            else if (state.pagination?.hasNextPage == true) DropdownMenuItem(text = { Text(L("Load more payments")) }, onClick = more)
            else if (state.payments.isEmpty()) DropdownMenuItem(text = { Text(L("No receipts with available credit.")) }, onClick = {}, enabled = false)
        }
    }
}
