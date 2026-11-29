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
import org.bayoumebytes.ledgerflow.features.customers.presentation.detail.CustomerDetail
import org.bayoumebytes.ledgerflow.features.products.presentation.detail.ProductDetail
import org.bayoumebytes.ledgerflow.features.payments.presentation.detail.PaymentDetail
import org.bayoumebytes.ledgerflow.features.invoices.presentation.detail.DemoInvoiceDetail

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
