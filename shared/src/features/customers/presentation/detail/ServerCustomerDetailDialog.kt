package org.bayoumebytes.ledgerflow.features.customers.presentation.detail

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
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayUnpaidBalance
import org.bayoumebytes.ledgerflow.features.customers.presentation.list.ArchiveConfirmMessage
import org.bayoumebytes.ledgerflow.features.customers.presentation.edit.EditCustomerRoute
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.PaymentRecordDialog
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayAddress
import org.bayoumebytes.ledgerflow.features.statements.presentation.remote.CustomerStatementRoute
import org.bayoumebytes.ledgerflow.features.invoices.presentation.detail.ServerInvoiceDetailDialog
import org.bayoumebytes.ledgerflow.features.payments.presentation.detail.ServerPaymentDetailDialog
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.PayableInvoice

private enum class CustomerDialogMode { Details, Statement, Edit, Payment, Advance, Invoice, PaymentDetail }

@Composable
fun ServerCustomerDetailDialog(
    customerId: String,
    close: () -> Unit,
    onCustomerUpdated: () -> Unit = {},
    onPaymentSaved: () -> Unit = {},
    onArchiveChanged: (archived: Boolean) -> Unit = {},
    onInvoiceRevised: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val presenter = remember(customerId, scope) {
        CustomerDetailPresenter(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    var mode by remember(customerId) { mutableStateOf(CustomerDialogMode.Details) }
    var selectedInvoiceId by remember(customerId) { mutableStateOf<String?>(null) }
    var selectedPaymentId by remember(customerId) { mutableStateOf<String?>(null) }
    var paymentRecorded by remember(customerId) { mutableStateOf(false) }
    LaunchedEffect(presenter) { presenter.load(customerId) }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    val customer = state.profile.data
    when {
        mode == CustomerDialogMode.Statement -> CustomerStatementRoute(customerId, close = { mode = CustomerDialogMode.Details })
        mode == CustomerDialogMode.Edit && customer != null -> EditCustomerDialog(
            customer = customer,
            close = { mode = CustomerDialogMode.Details },
            onSaved = { updated ->
                presenter.acceptUpdatedProfile(updated)
                mode = CustomerDialogMode.Details
                onCustomerUpdated()
            },
        )
        mode == CustomerDialogMode.Payment && customer != null -> PaymentRecordDialog(
            initialCustomer = customer,
            close = { mode = CustomerDialogMode.Details },
            onSaved = { mode = CustomerDialogMode.Details; presenter.load(customerId); onPaymentSaved() },
        )
        mode == CustomerDialogMode.Advance && customer != null -> PaymentRecordDialog(
            initialCustomer = customer,
            unallocatedOnly = true,
            balance = state.balance.data,
            applyToInvoices = ({ mode = CustomerDialogMode.Payment }).takeIf {
                state.invoices.data?.data?.any { PayableInvoice.from(it) != null } == true
            },
            close = { mode = CustomerDialogMode.Details },
            onSaved = { paymentRecorded = true; mode = CustomerDialogMode.Details; presenter.load(customerId); onPaymentSaved() },
        )
        mode == CustomerDialogMode.Invoice && selectedInvoiceId != null -> ServerInvoiceDetailDialog(
            invoiceId = selectedInvoiceId!!,
            close = { selectedInvoiceId = null; mode = CustomerDialogMode.Details },
            onPaymentSaved = { presenter.load(customerId); onPaymentSaved() },
            onRevised = { presenter.load(customerId); onInvoiceRevised() },
        )
        mode == CustomerDialogMode.PaymentDetail && selectedPaymentId != null -> ServerPaymentDetailDialog(
            paymentId = selectedPaymentId!!,
            close = { selectedPaymentId = null; mode = CustomerDialogMode.Details },
            onChanged = { presenter.load(customerId); onPaymentSaved() },
        )
        else -> CustomerDetailDialog(
            state, retry = { presenter.load(customerId) },
            viewStatement = { mode = CustomerDialogMode.Statement },
            editCustomer = { mode = CustomerDialogMode.Edit },
            addBalance = { mode = CustomerDialogMode.Advance }, paymentRecorded = paymentRecorded,
            recordPayment = { mode = CustomerDialogMode.Payment }, close = close,
            openInvoice = { selectedInvoiceId = it; mode = CustomerDialogMode.Invoice },
            openPayment = { selectedPaymentId = it; mode = CustomerDialogMode.PaymentDetail },
            setArchived = { archive -> presenter.setArchived(customerId, archive, onArchiveChanged) },
            setShowVoided = { presenter.setShowVoided(customerId, it) },
        )
    }
}

@Composable
private fun EditCustomerDialog(customer: CustomerDto, close: () -> Unit, onSaved: (CustomerDto) -> Unit) {
    var busy by remember { mutableStateOf(false) }
    FormDialog("Edit customer", close, dismissEnabled = !busy) {
        EditCustomerRoute(customer, onSaved, onBusy = { busy = it })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerDetailDialog(
    state: CustomerDetailState, retry: () -> Unit, viewStatement: () -> Unit,
    editCustomer: () -> Unit, addBalance: () -> Unit, paymentRecorded: Boolean, recordPayment: () -> Unit, close: () -> Unit,
    openInvoice: (String) -> Unit, openPayment: (String) -> Unit, setArchived: (Boolean) -> Unit,
    setShowVoided: (Boolean) -> Unit,
) {
    var confirmingArchive by remember { mutableStateOf(false) }
    FormDialog("Customer", close) {
        DetailSection(state.profile, retry) { customer ->
            if (customer.isArchived) {
                Badge("Archived")
                Text(L("This customer is archived. New invoices and payments are blocked until it is restored."), color = Muted)
            }
            val address = customer.displayAddress().takeUnless { it == "—" }.detailValue()
            CustomerProfile(
                name = customer.name.detailValue(), email = customer.email.detailValue(),
                phone = customer.phone.detailValue(), address = address,
                openingBalance = moneyOrMissing(customer.openingBalance?.amount, customer.openingBalance?.currency),
                currentBalance = moneyOrMissing(customer.currentBalance?.amount, customer.currentBalance?.currency),
                showBalances = true,
                editCustomer = editCustomer.takeIf {
                    state.profile.data != null && !state.profile.loading
                },
            )
        }
        Panel(Modifier.fillMaxWidth()) {
            DetailSection(state.balance, retry) { balance ->
                if (paymentRecorded) {
                    Text(
                        L("Payment recorded. New balance:") + " " + balanceOrZero(balance.summary?.netBalance, balance.accountingCurrency),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                InfoRow("Unallocated balance", balanceOrZero(balance.summary?.unallocatedCredits, balance.accountingCurrency), true)
                val opening = balance.openingBalance
                if (opening == null) {
                    InfoRow("Opening balance", balanceOrZero(balance.summary?.importedOpeningNet, balance.accountingCurrency))
                } else {
                    val parts = buildList {
                        add(L("Total") + " " + moneyOrMissing(opening.total, opening.currency))
                        if (opening.direction != "CREDIT") {
                            add(L("Paid") + " " + moneyOrMissing(opening.paid, opening.currency))
                            add(L("Remaining") + " " + moneyOrMissing(opening.remaining, opening.currency))
                        }
                    }
                    InfoRow("Opening balance", parts.joinToString(" · "))
                }
                InfoRow("Outstanding receivables · الذمم المستحقة", balance.displayUnpaidBalance(), true)
            }
        }
        // Profile actions use the loaded server customer.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("Record customer payment", addBalance, enabled = state.profile.data != null && !state.profile.loading)
            Action("Pay invoices", recordPayment, false, enabled = state.profile.data != null && !state.profile.loading)
            Action("View statement", viewStatement, false)
            val profile = state.profile.data
            if (profile != null && !state.profile.loading) OutlinedButton(
                { if (profile.isArchived) setArchived(false) else confirmingArchive = true },
                enabled = !state.archiveBusy,
            ) { Text(L(if (profile.isArchived) "Restore" else "Archive")) }
        }
        ErrorText(state.archiveError)
        if (confirmingArchive) ConfirmDialog(
            title = "Archive customer",
            message = ArchiveConfirmMessage,
            confirmLabel = "Archive",
            onConfirm = { confirmingArchive = false; setArchived(true) },
            onDismiss = { confirmingArchive = false },
        )
        SectionLabel("Related invoices")
        FilterChip(
            selected = state.showVoided,
            onClick = { setShowVoided(!state.showVoided) },
            label = { Text(L("Show voided")) },
        )
        DetailSection(state.invoices, retry) { page ->
            DataTable(
                listOf("Invoice", "Date", "Total", "Lifecycle"),
                page.data.map {
                    listOf(it.invoiceNumber.detailValue(), it.issueDate.detailValue(), moneyOrMissing(it.total, it.currency), it.status.detailValue())
                }, { index -> openInvoice(page.data[index].id) }, setOf(3),
            )
        }
        SectionLabel("Related payments")
        DetailSection(state.payments, retry) { page ->
            DataTable(
                listOf("Payment", "Date", "Amount"),
                page.data.map {
                    listOf(it.reference?.takeIf { ref -> ref.isNotBlank() } ?: it.id, it.paidAt?.substringBefore('T').detailValue(), moneyOrMissing(it.amount, it.currency))
                }, { index -> openPayment(page.data[index].id) },
            )
        }
    }
}

@Composable
private fun <T> DetailSection(section: CustomerDetailSection<T>, retry: () -> Unit, content: @Composable (T) -> Unit) {
    when {
        section.loading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        section.error != null -> {
            ErrorText(section.error)
            TextButton(retry) { Text(L("Retry")) }
        }
        section.data != null -> content(section.data)
        else -> Text(L(MissingFieldValue), color = Muted)
    }
}
