package org.example.ktckmp.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.demo.DemoStore
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.customers.presentation.edit.CreateCustomerRoute
import org.example.ktckmp.features.customers.presentation.edit.CustomerForm
import org.example.ktckmp.features.products.presentation.edit.ProductForm
import org.example.ktckmp.features.expenses.presentation.edit.ExpenseForm
import org.example.ktckmp.features.inventory.presentation.adjustment.AdjustmentForm
import org.example.ktckmp.features.invoices.presentation.edit.InvoiceForm
import org.example.ktckmp.features.invoices.presentation.edit.CreateInvoiceRoute
import org.example.ktckmp.features.payments.presentation.record.PaymentForm

@Composable
fun EditorDialog(editor: Editor, s: DemoState, store: DemoStore, close: () -> Unit, notify: (String) -> Unit, onInvoiceSaved: (Boolean) -> Unit = {}, onCustomerSaved: () -> Unit = {}) {
    var editorBusy by remember { mutableStateOf(false) }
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

            "Expense" -> ExpenseForm(s.expenses.firstOrNull { it.id == editor.id },
                { store.saveExpense(it); close(); notify("Expense saved.") })

            "Adjustment" -> AdjustmentForm(editor.id, s, store, { close(); notify("Stock adjusted.") })
            "Invoice" -> if (editor.id == 0) CreateInvoiceRoute(
                onSaved = { posted -> close(); notify(if (posted) "Invoice posted." else "Invoice saved."); onInvoiceSaved(posted) },
                onBusy = { editorBusy = it },
            ) else InvoiceForm(editor, s, store, { close(); notify("Invoice saved.") })
            "Payment" -> PaymentForm(editor, s, store, { close(); notify("Payment recorded.") })
        }
    }
}
