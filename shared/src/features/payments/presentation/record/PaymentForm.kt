package org.bayoumebytes.ledgerflow.features.payments.presentation.record

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.demo.DemoStore
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
fun ColumnScope.PaymentForm(editor: Editor, s: DemoState, store: DemoStore, done: () -> Unit) {
    val candidates = s.invoices.filter { s.remaining(it) > 0 }
    var customerId by remember {
        mutableStateOf(
            editor.customerId.takeIf { it != 0 } ?: candidates.firstOrNull { it.id == editor.id }?.customerId
            ?: candidates.firstOrNull()?.customerId ?: 1
        )
    }
    var invoiceId by remember {
        mutableStateOf(editor.id.takeIf { id -> candidates.any { it.id == id } }
            ?: candidates.firstOrNull { it.customerId == customerId }?.id ?: 0)
    }
    var amount by remember { mutableStateOf("") };
    var date by remember { mutableStateOf(DemoDate.Today) };
    var method by remember { mutableStateOf("Cash") };
    var reference by remember { mutableStateOf("") };
    var notes by remember { mutableStateOf("") };
    var error by remember { mutableStateOf<String?>(null) };
    var submitted by remember { mutableStateOf(false) }
    SelectField(
        "Customer",
        s.customer(customerId).name,
        s.customers.map { it.name },
        {
            customerId = s.customers[it].id; invoiceId = candidates.firstOrNull { it.customerId == customerId }?.id ?: 0
        })
    val invoices = candidates.filter { it.customerId == customerId };
    val invoice = invoices.firstOrNull { it.id == invoiceId }
    if (invoices.isEmpty()) {
        Text(L("This customer has no outstanding posted invoices."), color = Muted); return
    }
    SelectField(
        "Invoice",
        invoice?.number ?: "Select an invoice",
        invoices.map { it.number + " · " + money(s.remaining(it)) },
        { invoiceId = invoices[it].id })
    Field("Amount · USD", amount, { amount = it }); Field("Date · YYYY-MM-DD", date, { date = it });
    val methods = listOf("Cash", "Bank transfer", "Card"); SelectField(
        "Method",
        method,
        methods,
        { method = methods[it] }); Field("Reference", reference, { reference = it }); Field(
        "Notes",
        notes,
        { notes = it },
        single = false
    )
    if (invoice != null) Panel {
        val received = parseMoney(amount) ?: 0; InfoRow(
        "Previous customer balance",
        money(s.balance(customerId) - s.remaining(invoice))
    ); InfoRow("Invoice total", money(invoice.total)); InfoRow(
        "Already received",
        money(s.paid(invoice.id))
    ); InfoRow("Payment received", money(received)); InfoRow(
        "Remaining invoice balance",
        money(s.remaining(invoice) - received)
    ); HorizontalDivider(); InfoRow("Current balance · الرصيد الحالي", money(s.balance(customerId) - received), true)
    }
    Text(L("Recording categories only. No money is moved or processed."), fontSize = 11.sp, color = Muted); ErrorText(
        error
    )
    Action("Confirm payment", {
        if (!submitted) {
            val value = parseMoney(amount); if (value == null) error = "Enter a valid amount." else {
                submitted = true; error = store.recordPayment(
                    invoiceId,
                    value,
                    date,
                    method,
                    reference.trim(),
                    notes.trim()
                ); if (error == null) done() else submitted = false
            }
        }
    }, enabled = !submitted && invoice != null)
}
