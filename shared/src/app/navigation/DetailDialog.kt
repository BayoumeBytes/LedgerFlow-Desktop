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
import org.example.ktckmp.features.customers.presentation.detail.CustomerDetail
import org.example.ktckmp.features.products.presentation.detail.ProductDetail
import org.example.ktckmp.features.payments.presentation.detail.PaymentDetail
import org.example.ktckmp.features.invoices.presentation.detail.DemoInvoiceDetail

@Composable
fun DetailDialog(
    editor: Editor,
    s: DemoState,
    close: () -> Unit,
    edit: (Editor) -> Unit,
    statement: (Int) -> Unit,
    store: DemoStore,
    notify: (String) -> Unit,
) {
    val invoice = s.invoices.firstOrNull { editor.kind == "Invoice" && it.id == editor.id }
    val footer: (@Composable () -> Unit)? =
        when {
            invoice == null -> null
            invoice.lifecycle == Lifecycle.Draft -> ({
                Action("Edit draft", { edit(Editor("Invoice", invoice.id)) })
            })

            s.remaining(invoice) > 0 -> ({
                Action(
                    "Record payment",
                    { edit(Editor("Payment", invoice.id, invoice.customerId)) },
                )
            })

            else -> null
        }
    FormDialog(
        when (editor.kind) {
            "Invoice" -> "Invoice"
            "Payment" -> "Payment details"
            "Customer" -> "Customer details"
            else -> "Product details"
        },
        close,
        footer,
    ) {
        when (editor.kind) {
            "Customer" -> CustomerDetail(editor, s, edit, statement)
            "Product" -> ProductDetail(editor, s, edit)
            "Payment" -> PaymentDetail(editor, s)
            "Invoice" -> invoice?.let { DemoInvoiceDetail(it, s, store, notify) }
        }
    }
}
