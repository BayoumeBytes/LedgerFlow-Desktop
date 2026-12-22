package org.bayoumebytes.ledgerflow.features.payments.presentation.detail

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
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentCorrectionLabel
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits

@Composable
fun ServerPaymentDetailDialog(paymentId: String, close: () -> Unit, onChanged: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(paymentId, scope) { PaymentDetailsPresenter(PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL), CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), paymentId, scope) }
    val state by presenter.state.collectAsStateWithLifecycle()
    var refund by remember(paymentId) { mutableStateOf(false) }
    var reverse by remember(paymentId) { mutableStateOf(false) }
    var applyOpening by remember(paymentId) { mutableStateOf(false) }
    var notice by remember(paymentId) { mutableStateOf<String?>(null) }
    LaunchedEffect(presenter) { presenter.load() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    val payment = state.payment
    when {
        refund && payment != null -> org.bayoumebytes.ledgerflow.features.corrections.presentation.refund.RefundEditorDialog(
            initialPayment = payment, close = { refund = false; presenter.load() },
            onSaved = { refund = false; presenter.load(); onChanged() },
        )
        reverse && payment != null -> PaymentReversalDialog(payment,
            close = { reverse = false; presenter.load() }, onSaved = { result ->
                reverse = false
                val restored = result?.affectedOpeningBalance
                notice = restored?.reversedAmount?.let { "Opening balance remaining restored by" + " " + moneyOrMissing(it, restored.currency) }
                presenter.load(); onChanged()
            })
        applyOpening && payment != null && openingPayable(state) -> ApplyToOpeningDialog(payment, state.balance!!.openingBalance!!,
            close = { applyOpening = false },
            onSaved = { applyOpening = false; notice = "Applied to the opening balance."; presenter.load(); onChanged() },
            onStale = { applyOpening = false; notice = "This payment changed and was reloaded. Please try again."; presenter.load() })
        else -> FormDialog("Payment", close) {
            when {
                state.loading -> CircularProgressIndicator()
                state.error != null -> { ErrorText(state.error); TextButton(presenter::load) { Text(L("Retry")) } }
                payment != null -> {
                    notice?.let { Text(L(it), color = MaterialTheme.colorScheme.primary) }
                    Badge(if (payment.status == "REVERSED") "Reversed" else "Recorded")
                    Text(L(payment.reference ?: payment.id), style = MaterialTheme.typography.titleLarge.merge(LtrRecordTextStyle))
                    InfoRow(if (payment.status == "REVERSED") "Amount" else "Payment received", moneyOrMissing(payment.amount, payment.currency), true)
                    InfoRow("Customer", state.customer?.name.detailValue())
                    InfoRow("Date", payment.paidAt?.substringBefore('T').detailValue())
                    InfoRow("Method", paymentMethodLabel(payment.paymentMethod))
                    InfoRow("Reference", payment.reference.detailValue())
                    InfoRow("Notes", payment.notes.detailValue())
                    Panel(Modifier.fillMaxWidth()) {
                        InfoRow("Allocated amount", moneyOrMissing(payment.allocatedAmount, payment.currency))
                        InfoRow("Available credit", moneyOrMissing(payment.unallocatedAmount, payment.currency), true)
                        InfoRow("Refunded amount", moneyOrMissing(payment.refundedAmount, payment.currency))
                        InfoRow("Reversed amount", moneyOrMissing(payment.reversedAmount, payment.currency))
                        InfoRow("Current balance · الرصيد الحالي", state.balance?.let { balanceOrZero(it.summary?.netBalance, it.accountingCurrency) } ?: "—", true)
                    }
                    val native = payment.accounting != null && payment.status == "POSTED" && payment.version > 0
                    if (native && (org.bayoumebytes.ledgerflow.features.corrections.presentation.components.availableCreditUnits(payment.unallocatedAmount, payment.currency) ?: 0) > 0)
                        Action("Record refund", { refund = true }, false)
                    if (payment.status == "POSTED" && openingPayable(state) &&
                        (paymentUnits(payment.unallocatedAmount, payment.currency, enforceReceiptMaximum = false) ?: 0) > 0)
                        Action("Apply to opening balance", { applyOpening = true }, false)
                    SectionLabel("Allocations")
                    if (payment.allocations.isEmpty()) Text(L("No invoice allocations. Funds remain as customer credit."), color = Muted)
                    payment.allocations.forEach { row -> key(row.id) { Panel(Modifier.fillMaxWidth()) {
                        if (row.invoiceId == null) {
                            InfoRow("Applied to", L("Opening balance"))
                            InfoRow("Payment allocated", moneyOrMissing(row.paymentAmount, payment.currency))
                        } else {
                            InfoRow("Invoice", row.invoiceNumber ?: row.invoiceId)
                            InfoRow("Payment allocated", moneyOrMissing(row.paymentAmount, payment.currency))
                            InfoRow("Invoice amount", moneyOrMissing(row.invoiceAmount, row.invoiceCurrency))
                        }
                    } } }
                    if (native && paymentUnits(payment.refundedAmount, payment.currency) == 0L)
                        TextButton({ reverse = true }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(L("Reverse payment")) }
                    SectionLabel("Refund and reversal history")
                    val history = state.history
                    when {
                        state.historyLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        state.historyError != null -> { ErrorText(state.historyError); TextButton({ presenter.history(state.historyPage) }) { Text(L("Retry")) } }
                        history != null -> {
                            DataTable(listOf("Date", "Type", "Amount", "Reason"), history.data.map { listOf(it.postedAt?.substringBefore('T').detailValue(), paymentCorrectionLabel(it.kind), moneyOrMissing(it.amount, it.currency), it.reason.detailValue()) }, null)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton({ presenter.history(state.historyPage - 1) }, enabled = state.historyPage > 1) { Text(L("Previous")) }
                                Text(L("Page") + " ${state.historyPage} " + L("of") + " ${history.pagination.totalPages.coerceAtLeast(1)}")
                                TextButton({ presenter.history(state.historyPage + 1) }, enabled = history.pagination.hasNextPage) { Text(L("Next")) }
                            }
                        }
                    }
                    Text(L("Recording only. No payment processing or bank connection."), color = Muted)
                }
            }
        }
    }
}

private fun openingPayable(state: PaymentDetailsState) = state.balance?.openingBalance?.payable == true
