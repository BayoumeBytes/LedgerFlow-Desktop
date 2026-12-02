package org.bayoumebytes.ledgerflow.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.demo.DemoStore
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.presentation.edit.CreateCustomerRoute
import org.bayoumebytes.ledgerflow.features.customers.presentation.edit.CustomerForm
import org.bayoumebytes.ledgerflow.features.products.presentation.edit.ProductForm
import org.bayoumebytes.ledgerflow.features.expenses.presentation.edit.ExpenseForm
import org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment.AdjustmentForm
import org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.InvoiceForm
import org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.CreateInvoiceRoute
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.PaymentForm
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesViewModel

@Composable
fun EditorDialog(editor: Editor, s: DemoState, store: DemoStore, close: () -> Unit, notify: (String) -> Unit, expensesVm: ExpensesViewModel, onInvoiceSaved: (Boolean) -> Unit = {}, onCustomerSaved: () -> Unit = {}) {
    var editorBusy by remember { mutableStateOf(false) }
    var expenseError by remember { mutableStateOf<String?>(null) }
    FormDialog(
        when (editor.kind) {
            "Invoice" -> if (editor.id == 0) "Create invoice" else "Edit draft"; "Customer" -> if (editor.id == 0) "Add customer" else "Edit customer"; "Product" -> if (editor.id == 0) "Add product" else "Edit product"; "Expense" -> if (editor.id == 0) "Add expense" else "Edit expense"; "Payment" -> "Record payment"; else -> "Adjust stock"
        }, close, dismissEnabled = !editorBusy
    ) {
        when (editor.kind) {
            "Customer" -> if (editor.id == 0) CreateCustomerRoute(
                onSaved = { close(); notify("Customer saved."); onCustomerSaved() },
                onBusy = { editorBusy = it },
            ) else CustomerForm(s.customers.firstOrNull { it.id == editor.id },
                { store.saveCustomer(it); close(); notify("Customer saved.") })

            "Product" -> ProductForm(
                s.products.firstOrNull { it.id == editor.id },
                s,
                { store.saveProduct(it); close(); notify("Product saved.") })

            "Expense" -> ExpenseForm(
                busy = editorBusy,
                error = expenseError,
                save = { request, operationId ->
                    editorBusy = true
                    expenseError = null
                    expensesVm.create(
                        request,
                        operationId,
                        onSaved = { editorBusy = false; close(); notify("Expense saved.") },
                        onError = { message -> editorBusy = false; expenseError = message },
                    )
                },
            )

            "Adjustment" -> AdjustmentForm(editor.id, s, store, { close(); notify("Stock adjusted.") })
            "Invoice" -> if (editor.id == 0) CreateInvoiceRoute(
                onSaved = { posted -> close(); notify(if (posted) "Invoice posted." else "Invoice saved."); onInvoiceSaved(posted) },
                onBusy = { editorBusy = it },
            ) else InvoiceForm(editor, s, store, { close(); notify("Invoice saved.") })
            "Payment" -> PaymentForm(editor, s, store, { close(); notify("Payment recorded.") })
        }
    }
}
