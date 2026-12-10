package org.bayoumebytes.ledgerflow.app.navigation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.FormDialog
import org.bayoumebytes.ledgerflow.features.customers.presentation.edit.CreateCustomerRoute
import org.bayoumebytes.ledgerflow.features.expenses.data.dto.CreateExpenseRequest
import org.bayoumebytes.ledgerflow.features.expenses.presentation.edit.ExpenseForm
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesViewModel
import org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.CreateInvoiceRoute

@Composable
fun EditorDialog(
    editor: Editor,
    close: () -> Unit,
    notify: (String) -> Unit,
    expensesVm: ExpensesViewModel,
    onInvoiceSaved: (Boolean) -> Unit = {},
    onCustomerSaved: () -> Unit = {},
) {
    var busy by remember { mutableStateOf(false) }
    var expenseError by remember { mutableStateOf<String?>(null) }
    FormDialog(
        when (editor.kind) {
            "Invoice" -> "Create invoice"
            "Customer" -> "Add customer"
            "Expense" -> "Add expense"
            else -> "New record"
        },
        close,
        dismissEnabled = !busy,
    ) {
        when (editor.kind) {
            "Invoice" -> CreateInvoiceRoute(
                onSaved = { posted ->
                    close()
                    notify(if (posted) "Invoice posted." else "Invoice saved.")
                    onInvoiceSaved(posted)
                },
                onBusy = { busy = it },
            )
            "Customer" -> CreateCustomerRoute(
                onSaved = {
                    close()
                    notify("Customer saved.")
                    onCustomerSaved()
                },
                onBusy = { busy = it },
            )
            "Expense" -> OnlineExpenseForm(
                busy = busy,
                error = expenseError,
                expensesVm = expensesVm,
                setBusy = { busy = it },
                setError = { expenseError = it },
                close = close,
                notify = notify,
            )
            else -> Text(L("This action is unavailable."))
        }
    }
}

@Composable
private fun ColumnScope.OnlineExpenseForm(
    busy: Boolean,
    error: String?,
    expensesVm: ExpensesViewModel,
    setBusy: (Boolean) -> Unit,
    setError: (String?) -> Unit,
    close: () -> Unit,
    notify: (String) -> Unit,
) {
    ExpenseForm(busy, error) { request: CreateExpenseRequest, operationId: String ->
        setBusy(true)
        setError(null)
        expensesVm.create(
            request,
            operationId,
            onSaved = { setBusy(false); close(); notify("Expense saved.") },
            onError = { message -> setBusy(false); setError(message) },
        )
    }
}
