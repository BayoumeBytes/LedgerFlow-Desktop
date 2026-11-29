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
import org.bayoumebytes.ledgerflow.features.customers.presentation.edit.EditCustomerRoute
import org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.CreateInvoiceRoute
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.PaymentRecordDialog
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayAddress
import org.bayoumebytes.ledgerflow.features.statements.presentation.remote.CustomerStatementRoute

private enum class CustomerDialogMode { Details, Statement, Edit, Invoice, Payment }

@Composable
fun ServerCustomerDetailDialog(
    customerId: String,
    close: () -> Unit,
    onCustomerUpdated: () -> Unit = {},
    onInvoiceSaved: (Boolean) -> Unit = {},
    onPaymentSaved: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val presenter = remember(customerId, scope) {
        CustomerDetailPresenter(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    var mode by remember(customerId) { mutableStateOf(CustomerDialogMode.Details) }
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
        mode == CustomerDialogMode.Invoice && customer != null -> CustomerInvoiceDialog(
            customer = customer,
            close = { mode = CustomerDialogMode.Details },
            onSaved = { posted ->
                mode = CustomerDialogMode.Details
                presenter.load(customerId)
                onInvoiceSaved(posted)
            },
        )
        mode == CustomerDialogMode.Payment && customer != null -> PaymentRecordDialog(
            initialCustomer = customer,
            close = { mode = CustomerDialogMode.Details },
            onSaved = { mode = CustomerDialogMode.Details; presenter.load(customerId); onPaymentSaved() },
        )
        else -> CustomerDetailDialog(
            state, retry = { presenter.load(customerId) },
            viewStatement = { mode = CustomerDialogMode.Statement },
            editCustomer = { mode = CustomerDialogMode.Edit },
            newInvoice = { mode = CustomerDialogMode.Invoice }, recordPayment = { mode = CustomerDialogMode.Payment }, close = close,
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

@Composable
private fun CustomerInvoiceDialog(customer: CustomerDto, close: () -> Unit, onSaved: (Boolean) -> Unit) {
    var busy by remember { mutableStateOf(false) }
    FormDialog("Create invoice", close, dismissEnabled = !busy) {
        CreateInvoiceRoute(onSaved, onBusy = { busy = it }, initialCustomer = customer)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerDetailDialog(
    state: CustomerDetailState, retry: () -> Unit, viewStatement: () -> Unit,
    editCustomer: () -> Unit, newInvoice: () -> Unit, recordPayment: () -> Unit, close: () -> Unit,
) {
    FormDialog("Customer", close) {
        DetailSection(state.profile, retry) { customer ->
            val address = customer.displayAddress().takeUnless { it == "—" }.detailValue()
            CustomerProfile(
                name = customer.name.detailValue(), email = customer.email.detailValue(),
                phone = customer.phone.detailValue(), address = address,
                showBalances = false,
            )
        }
        Panel(Modifier.fillMaxWidth()) {
            DetailSection(state.balance, retry) { balance ->
                InfoRow("Opening balance", balanceOrZero(balance.summary?.importedOpeningNet, balance.accountingCurrency))
                InfoRow("Current balance · الرصيد الحالي", balanceOrZero(balance.summary?.netBalance, balance.accountingCurrency), true)
            }
        }
        // Profile actions use the loaded server customer, never the local demo editor IDs.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("Edit customer", editCustomer, false, enabled = state.profile.data != null && !state.profile.loading)
            Action("View statement", viewStatement, false)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("New invoice", newInvoice, enabled = state.profile.data != null && !state.profile.loading)
            Action("Record payment", recordPayment, false, enabled = state.profile.data != null && !state.profile.loading)
        }
        SectionLabel("Related invoices")
        DetailSection(state.invoices, retry) { page ->
            DataTable(
                listOf("Invoice", "Date", "Total", "Lifecycle"),
                page.data.map {
                    listOf(it.invoiceNumber.detailValue(), it.issueDate.detailValue(), moneyOrMissing(it.total, it.currency), it.status.detailValue())
                }, null, setOf(3),
            )
        }
        SectionLabel("Related payments")
        DetailSection(state.payments, retry) { page ->
            DataTable(
                listOf("Payment", "Date", "Amount"),
                page.data.map {
                    listOf(it.reference?.takeIf { ref -> ref.isNotBlank() } ?: it.id, it.paidAt?.substringBefore('T').detailValue(), moneyOrMissing(it.amount, it.currency))
                }, null,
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
