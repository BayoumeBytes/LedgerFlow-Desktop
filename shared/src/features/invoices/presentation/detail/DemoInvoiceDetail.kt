package org.example.ktckmp.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.L
import org.example.ktckmp.core.demo.DemoStore
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.app.LedgerTheme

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
    LedgerTheme(ThemeChoice.Light) {
        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        s.company.name,
                        style = RecordTextStyle,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = Teal,
                    )
                    Text(
                        s.company.address,
                        style = RecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        s.company.email,
                        style = LtrRecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                    )
                    Text(
                        s.company.phone,
                        style = LtrRecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                    )
                }
                Column {
                    Text(L("INVOICE"), fontSize = 11.sp, color = Muted, letterSpacing = 2.sp)
                    Text(
                        invoice.number,
                        style = LtrRecordTextStyle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            HorizontalDivider(
                Modifier.padding(vertical = 24.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(L("BILL TO"), fontSize = 9.sp, color = Muted, letterSpacing = 1.sp)
            Text(
                s.customer(invoice.customerId).name,
                style = RecordTextStyle,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                s.customer(invoice.customerId).address,
                style = RecordTextStyle,
                fontSize = 11.sp,
                color = Muted,
            )
            Spacer(Modifier.height(12.dp))
            InfoRow("Issue date", invoice.issued)
            InfoRow("Due date", invoice.due)
            Spacer(Modifier.height(18.dp))
            DataTable(
                listOf("Description", "Quantity", "Unit price", "Amount"),
                invoice.lines.map {
                    listOf(it.description, it.quantity.toString(), money(it.price), money(it.total))
                },
                null,
            )
            Spacer(Modifier.height(16.dp))
            InfoRow("Subtotal", money(invoice.subtotal))
            InfoRow("Discount", money(invoice.discountAmount) + " (${invoice.discount}%)")
            InfoRow("Tax", money(invoice.taxAmount) + " (${invoice.tax}%)")
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            InfoRow("Invoice total", money(invoice.total), true)
            InfoRow("Payments received", money(s.paid(invoice.id)))
            InfoRow("Remaining invoice balance", money(s.remaining(invoice)), true)
            Spacer(Modifier.height(20.dp))
            Text(L("Payment terms") + ": " + invoice.terms, fontSize = 11.sp, color = Muted)
            if (invoice.notes.isNotBlank())
                Text(
                    invoice.notes,
                    fontSize = 11.sp,
                    color = Muted,
                    modifier = Modifier.padding(top = 10.dp),
                )
            Text(
                s.company.footer,
                fontSize = 11.sp,
                color = Teal,
                modifier = Modifier.padding(top = 22.dp),
            )
        }
    }
    Panel {
        InfoRow(
            "Previous customer balance",
            money(s.balance(invoice.customerId) - s.remaining(invoice)),
        )
        InfoRow("Invoice total", money(invoice.total))
        InfoRow("Payment received", money(s.paid(invoice.id)))
        InfoRow("Remaining invoice balance", money(s.remaining(invoice)))
        HorizontalDivider()
        InfoRow("Current balance · الرصيد الحالي", money(s.balance(invoice.customerId)), true)
    }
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
