package org.example.ktckmp.features.records

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.Editor
import org.example.ktckmp.app.L
import org.example.ktckmp.app.LedgerTheme
import org.example.ktckmp.core.demo.DemoStore
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.invoices.ApiInvoiceStatus
import org.example.ktckmp.features.invoices.InvoiceDto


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
            "Customer" ->
                s.customers
                    .firstOrNull { it.id == editor.id }
                    ?.let { c ->
                        Text(
                            c.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        InfoRow("Email", c.email)
                        InfoRow("Phone", c.phone)
                        InfoRow("Address", c.address)
                        Panel {
                            InfoRow("Opening balance", money(c.opening))
                            InfoRow("Current balance · الرصيد الحالي", money(s.balance(c.id)), true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action("Edit customer", { edit(Editor("Customer", c.id)) }, false)
                            Action("View statement", { statement(c.id) }, false)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action("New invoice", { edit(Editor("Invoice", customerId = c.id)) })
                            Action(
                                "Record payment",
                                { edit(Editor("Payment", customerId = c.id)) },
                                false,
                            )
                        }
                        SectionLabel("Related invoices")
                        val invoices = s.invoices.filter { it.customerId == c.id }
                        DataTable(
                            listOf("Invoice", "Date", "Total", "Lifecycle"),
                            invoices.map {
                                listOf(it.number, it.issued, money(it.total), it.lifecycle.name)
                            },
                            {},
                            setOf(3),
                        )
                        SectionLabel("Related payments")
                        val payments = s.payments.filter { it.customerId == c.id }
                        DataTable(
                            listOf("Payment", "Date", "Amount"),
                            payments.map { listOf(it.number, it.date, money(it.amount)) },
                            {},
                        )
                    }

            "Product" ->
                s.products
                    .firstOrNull { it.id == editor.id }
                    ?.let { p ->
                        Badge(if (p.active) "Active" else "Archived")
                        Text(
                            p.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        InfoRow("SKU", p.sku)
                        InfoRow("Category", p.category)
                        InfoRow("Unit", p.unit)
                        InfoRow("Selling price", money(p.price))
                        InfoRow("Cost", money(p.cost))
                        InfoRow("Stock on hand", p.stock.toString(), true)
                        InfoRow("Low-stock threshold", p.threshold.toString())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action("Edit product", { edit(Editor("Product", p.id)) }, false)
                            Action("Adjust stock", { edit(Editor("Adjustment", p.id)) })
                        }
                        SectionLabel("Stock movement history")
                        val moves =
                            s.movements.filter { it.productId == p.id }.sortedByDescending { it.id }
                        DataTable(
                            listOf("Date", "Quantity", "Type", "Reference"),
                            moves.map {
                                listOf(
                                    it.date,
                                    if (it.quantity > 0) "+${it.quantity}"
                                    else it.quantity.toString(),
                                    it.type,
                                    it.reference,
                                )
                            },
                            {},
                        )
                    }

            "Invoice" -> invoice?.let { InvoiceDetail(it, s, store, notify) }
            "Payment" ->
                s.payments
                    .firstOrNull { it.id == editor.id }
                    ?.let { p ->
                        val inv = s.invoices.first { it.id == p.invoiceId }
                        Badge("Recorded")
                        Text(
                            p.number,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            money(p.amount),
                            fontSize = 32.sp,
                            color = Teal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        InfoRow("Customer", s.customer(p.customerId).name)
                        InfoRow("Invoice", inv.number)
                        InfoRow("Date", p.date)
                        InfoRow("Method", p.method)
                        InfoRow("Reference", p.reference.ifBlank { "—" })
                        InfoRow("Notes", p.notes.ifBlank { "—" })
                        Panel {
                            InfoRow("Customer balance before payment", money(p.previousBalance))
                            InfoRow("Invoice total", money(inv.total))
                            InfoRow("Payment received", money(p.amount))
                            InfoRow(
                                "Customer balance after payment",
                                money(p.previousBalance - p.amount),
                                true,
                            )
                            HorizontalDivider()
                            InfoRow("Remaining invoice balance · today", money(s.remaining(inv)))
                            InfoRow(
                                "Current balance · الرصيد الحالي",
                                money(s.balance(p.customerId)),
                                true,
                            )
                        }
                        Text(
                            L("Recording only. No payment processing or bank connection."),
                            fontSize = 11.sp,
                            color = Muted,
                        )
                    }
        }
    }
}

@Composable
fun DetailDialog(
    invoice: InvoiceDto,
    close: () -> Unit,
    onRecordPayment: () -> Unit,
    onVoidInstance: () -> Unit
) {
    FormDialog("Invoice", close) {
        InvoiceDetail(
            invoice = invoice,
            onRecordPayment = onRecordPayment,
            onVoidInvoice = onVoidInstance
        )
    }
}

@Composable
private fun ColumnScope.InvoiceDetail(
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


@Composable
private fun ColumnScope.InvoiceDetail(
    invoice: InvoiceDto,
    onRecordPayment: () -> Unit,
    onVoidInvoice: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Badge(invoice.status.name)
        if (invoice.status == ApiInvoiceStatus.Issued) Badge(invoice.paymentStatus)
        if (invoice.isOverdue) Badge("Overdue")
    }
    LedgerTheme(ThemeChoice.Light) {
        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        invoice.company.companyname,
                        style = RecordTextStyle,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = Teal,
                    )
                    Text(
                        invoice.company.address,
                        style = RecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        invoice.company.phonenumber,
                        style = LtrRecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                    )
                }
                Column {
                    Text(L("INVOICE"), fontSize = 11.sp, color = Muted, letterSpacing = 2.sp)
                    Text(
                        invoice.invoiceNumber,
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
                invoice.client.fullName,
                style = RecordTextStyle,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "Client address here",
                style = RecordTextStyle,
                fontSize = 11.sp,
                color = Muted,
            )
            Spacer(Modifier.height(12.dp))
            InfoRow("Issue date", invoice.issued)
            InfoRow("Due date", invoice.dueDate)
            Spacer(Modifier.height(18.dp))
            DataTable(
                listOf("Description", "Quantity", "Unit price", "Amount"),
                listOf(
                    listOf(
                        invoice.description,
                        invoice.quantity.toString(),
                        invoice.unitPrice.toString(),
                        money(invoice.lineTotal.usd),
                    )
                ),
                null,
            )
            Spacer(Modifier.height(16.dp))
            InfoRow("Subtotal", money(invoice.subTotal))
            InfoRow("Discount", money(invoice.discountAmount.usd) + " (${invoice.discountPercent}%)")
            InfoRow("Tax", money(invoice.taxAmount.usd) + " (${invoice.taxPercent}%)")
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            InfoRow("Invoice total", money(invoice.invoiceTotal.usd), true)
            InfoRow("Payments received", money(invoice.amountPaid.usd))
            InfoRow(
                "Remaining invoice balance",
                money(invoice.lineTotal.usd),
                true
            )
            Spacer(Modifier.height(20.dp))
            Text(L("Payment terms") + ": " + invoice.description, fontSize = 11.sp, color = Muted)
            if (invoice.description.isNotBlank())
                Text(
                    invoice.description,
                    fontSize = 11.sp,
                    color = Muted,
                    modifier = Modifier.padding(top = 10.dp),
                )
            invoice.company.invoiceFooter?.let {
                Text(
                    it,
                    fontSize = 11.sp,
                    color = Teal,
                    modifier = Modifier.padding(top = 22.dp),
                )
            }
        }
    }
    Panel {
        InfoRow(
            "Previous customer balance",
            money(invoice.previousBalanceAtIssue.usd),
        )
        InfoRow("Invoice total", money(invoice.invoiceTotal.usd))
        InfoRow("Payment received", money(invoice.amountPaid.usd))
        InfoRow("Remaining invoice balance", money(invoice.lineTotal.usd))
        HorizontalDivider()
        InfoRow(
            "Current balance · الرصيد الحالي",
            money((invoice.previousBalanceAtIssue.usd.toLong() - invoice.lineTotal.usd.toLong()).toString()),
            true
        )
    }
    if (invoice.status == ApiInvoiceStatus.Issued) {
        var confirming by remember { mutableStateOf(false) }
        var reason by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        if (invoice.amountPaid.usd.toLong() > 0 && invoice.amountPaid.lbp.toLong() > 0)
            Text(
                L("invoices with payments cannot be voided."),
                color = Muted,
                fontSize = 11.sp,
            )
        else if (!confirming)
            TextButton({ confirming = s with payments cannot true }) {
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
