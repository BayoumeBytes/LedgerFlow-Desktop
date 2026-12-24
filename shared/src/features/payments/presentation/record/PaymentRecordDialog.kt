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
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerArchivedNotice
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerBalanceDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.overpaymentCredit
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel

@Composable
fun PaymentRecordDialog(
    close: () -> Unit, onSaved: (List<PaymentDetailDto>) -> Unit,
    initialCustomer: CustomerDto? = null, initialInvoice: PayableInvoice? = null,
    unallocatedOnly: Boolean = false,
    /** Customer-payment form context: the balance it reduces and the escape hatch to the invoice flow. */
    balance: CustomerBalanceDto? = null, applyToInvoices: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope, initialCustomer?.id, initialInvoice?.id, unallocatedOnly) {
        PaymentRecordPresenter(
            PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            scope, initialCustomer, initialInvoice, unallocatedOnly, balance?.accountingCurrency, balance?.openingBalance,
        )
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val picker by presenter.picker.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.start() }

    FormDialog(if (unallocatedOnly) "Record customer payment" else "Record payment", close, dismissEnabled = !state.saving) {
        if (unallocatedOnly) {
            InfoRow("Customer", picker.selected?.name.detailValue())
            if (balance?.summary?.netBalance != null) {
                InfoRow("Current balance", balanceOrZero(balance.summary.netBalance, balance.accountingCurrency), true)
            }
            Text(L("This payment reduces the customer's overall balance (opening balance and invoices). It isn't applied to a specific invoice."), color = Muted)
            if (!state.locked) {
                val currencies = listOf("USD", "LBP")
                SelectField("Payment currency", state.currency, currencies, { index ->
                    presenter.update { it.copy(tenderCurrency = currencies[index], amount = "", openingAmount = null) }
                })
            } else {
                InfoRow("Payment currency", state.currency)
            }
            TenderAmount(state.currency, state.amount, state.amountError, !state.locked) { value ->
                presenter.update { it.copy(amount = value) }
            }
            state.opening?.let { opening ->
                SectionLabel("Apply this payment to")
                if (!state.locked) {
                    val choices = listOf("Leave as customer credit", "Opening balance")
                    SelectField("Apply this payment to", choices[if (state.applyOpening) 1 else 0], choices.map { L(it) }, { index ->
                        presenter.update { it.copy(applyOpening = index == 1, openingAmount = null) }
                    })
                } else {
                    InfoRow("Apply this payment to", L(if (state.applyOpening) "Opening balance" else "Leave as customer credit"))
                }
                if (state.applyOpening) {
                    InfoRow("Opening balance remaining", moneyOrMissing(opening.remaining, opening.currency))
                    OutlinedTextField(
                        state.effectiveOpeningAmount, { value -> presenter.update { it.copy(openingAmount = value) } },
                        label = { Text(L("Amount applied to opening balance")) }, modifier = Modifier.fillMaxWidth(),
                        enabled = !state.locked, singleLine = true,
                        isError = state.openingAmountError != null && state.amount.isNotEmpty(),
                    )
                    if (state.amount.isNotEmpty()) ErrorText(state.openingAmountError)
                    if (opening.currency != state.currency) Text(L("The server applies the exchange rate and checks the remaining opening balance."), color = Muted)
                }
            }
            val credit = overpaymentCredit(balance?.summary?.netBalance, state.amount, state.currency, balance?.accountingCurrency)
            if (credit != null) Text(L("This will leave the customer with a credit of") + " " + credit.display(state.currency), color = Muted)
            if (!state.locked) {
                val methods = listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")
                SelectField("Method", paymentMethodLabel(state.method), methods.map(::paymentMethodLabel), {
                    presenter.update { current -> current.copy(method = methods[it]) }
                })
                OutlinedTextField(
                    state.reference, { value -> presenter.update { it.copy(reference = value) } },
                    label = { Text(L("Reference (optional)")) }, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    state.notes, { value -> presenter.update { it.copy(notes = value) } },
                    label = { Text(L("Notes")) }, modifier = Modifier.fillMaxWidth(),
                )
            } else {
                InfoRow("Method", L(paymentMethodLabel(state.method)))
                InfoRow("Reference", state.reference.detailValue())
                InfoRow("Notes", state.notes.detailValue())
            }
        } else if (initialInvoice != null || state.locked) {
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
            if (!state.locked && state.secondAmount == null) {
                val currencies = listOf("USD", "LBP")
                SectionLabel("Payment currency")
                SelectField("Payment currency", state.currency, currencies, { index ->
                    presenter.update { it.copy(tenderCurrency = currencies[index], amount = "") }
                })
            }
            TenderAmount(state.currency, state.amount, state.amountError, !state.locked) { value ->
                presenter.update { it.copy(amount = value) }
            }
            state.excessAmount?.let {
                Text(L("Amount above the invoice balance") + ": " + it.display(state.currency), color = Muted)
                Text(L("The extra pays the customer's other unpaid invoices first; the rest stays as customer credit."), color = Muted)
            }
            val secondAmount = state.secondAmount
            if (secondAmount != null) {
                TenderAmount(state.secondCurrency, secondAmount, state.secondAmountError, !state.locked) { value ->
                    presenter.update { it.copy(secondAmount = value) }
                }
            }
            if (!state.locked) {
                TextButton({
                    presenter.update { it.copy(secondAmount = if (it.secondAmount == null) "" else null) }
                }) {
                    Text(L(if (secondAmount == null) "Add another currency" else "Remove second currency"))
                }
            }
            if (secondAmount != null || state.currency != invoice.currency) {
                Text(L("The server applies the exchange rate and checks the remaining invoice balance."), color = Muted)
            }
            val methods = listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")
            if (state.locked) InfoRow("Method", L(paymentMethodLabel(state.method)))
            else SelectField("Method", paymentMethodLabel(state.method), methods.map(::paymentMethodLabel), { presenter.update { current -> current.copy(method = methods[it]) } })
            OutlinedTextField(
                state.reference, { value -> presenter.update { it.copy(reference = value) } },
                label = { Text(L("Reference")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked,
            )
            OutlinedTextField(
                state.notes, { value -> presenter.update { it.copy(notes = value) } },
                label = { Text(L("Notes")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked,
            )
        }
        CustomerArchivedNotice(picker, onRestore = { presenter.picker.restoreSelected() })
        ErrorText(state.error)
        if (state.locked && !state.saving) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        Action(
            if (unallocatedOnly) "Record customer payment" else "Record payment",
            { presenter.save(onSaved) },
            enabled = !state.saving && !picker.selectedArchived && state.amountError == null && state.secondAmountError == null && state.openingAmountError == null,
        )
        if (unallocatedOnly && applyToInvoices != null && !state.locked) {
            TextButton(applyToInvoices) { Text(L("Apply to invoices instead")) }
        }
    }
}

@Composable
private fun TenderAmount(currency: String, amount: String, error: String?, enabled: Boolean, onChange: (String) -> Unit) {
    val visibleError = error.takeIf { amount.isNotBlank() }
    OutlinedTextField(
        amount, onChange,
        label = { Text(L("Amount") + " · " + currency) },
        modifier = Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
        isError = visibleError != null,
        supportingText = visibleError?.let { message -> { Text(L(message)) } },
    )
}
