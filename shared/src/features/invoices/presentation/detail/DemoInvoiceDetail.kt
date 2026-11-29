package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.demo.DemoStore
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.DemoInvoiceDetail(
    invoice: Invoice,
    s: DemoState,
    store: DemoStore,
    notify: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Badge(invoice.lifecycle.name)
        if (invoice.lifecycle == Lifecycle.Posted) Badge(s.paymentStatus(invoice))
        if (s.overdue(invoice)) Badge("Overdue")
    }
    val document = InvoiceDocumentState(
        companyName = s.company.name, companyAddress = s.company.address,
        companyEmail = s.company.email, companyPhone = s.company.phone,
        number = invoice.number, customerName = s.customer(invoice.customerId).name,
        customerAddress = s.customer(invoice.customerId).address,
        issueDate = invoice.issued, dueDate = invoice.due,
        lines = invoice.lines.map {
            listOf(it.description, it.quantity.toString(), money(it.price), money(it.total))
        },
        subtotal = money(invoice.subtotal),
        discount = money(invoice.discountAmount) + " (${invoice.discount}%)",
        tax = money(invoice.taxAmount) + " (${invoice.tax}%)",
        total = money(invoice.total), paid = money(s.paid(invoice.id)),
        remaining = money(s.remaining(invoice)), terms = invoice.terms,
        notes = invoice.notes, footer = s.company.footer,
        previousBalance = money(s.balance(invoice.customerId) - s.remaining(invoice)),
        currentBalance = money(s.balance(invoice.customerId)),
    )
    InvoiceDocument(document)
    InvoiceBalanceSummary(document)
    if (invoice.lifecycle == Lifecycle.Posted && s.role != DemoRole.Salesperson) {
        var confirming by remember { mutableStateOf(false) }
        var reason by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        if (s.paid(invoice.id) > 0)
            Text(
                L("Demo limitation: invoices with payments cannot be voided."),
                color = Muted,
                fontSize = 11.sp,
            )
        else if (!confirming)
            TextButton({ confirming = true }) {
                Text(L("Void invoice"), color = MaterialTheme.colorScheme.error)
            }
        else
            Panel {
                SectionLabel("Confirm void")
                Text(
                    L("This reverses the invoice balance and restores stock locally."),
                    fontSize = 11.sp,
                    color = Muted,
                )
                Field("Void reason", reason, { reason = it })
                ErrorText(error)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action(
                        "Confirm void",
                        {
                            error = store.voidInvoice(invoice.id, reason)
                            if (error == null) {
                                confirming = false
                                notify("Invoice voided.")
                            }
                        },
                    )
                    TextButton({ confirming = false }) { Text(L("Cancel")) }
                }
            }
    }
    if (invoice.lifecycle == Lifecycle.Void) InfoRow("Void reason", invoice.voidReason)
}
