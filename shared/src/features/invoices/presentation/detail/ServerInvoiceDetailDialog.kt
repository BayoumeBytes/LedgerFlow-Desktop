package org.example.ktckmp.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.L
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.invoices.data.dto.InvoiceListItemDto
import org.example.ktckmp.features.invoices.presentation.InvoiceMoneyFormatting.display

/** Summary of the loaded list row. Full items require the separate detail endpoint. */
@Composable
fun ServerInvoiceDetailDialog(invoice: InvoiceListItemDto, close: () -> Unit) {
    FormDialog(
        title = "Invoice",
        close = close,
    ) {
        val paymentStatusLabel = when (invoice.paymentStatus) {
            "UNPAID" -> L("Unpaid")
            "PARTIALLY_PAID" -> L("Partially paid")
            "PAID" -> L("Paid")
            else -> L("Unknown")
        }
        Badge(when (invoice.status) {
            "DRAFT" -> "Draft"
            "ISSUED" -> "Posted"
            "VOIDED", "VOID" -> "Void"
            else -> invoice.status
        })
        InfoRow("Invoice", invoice.invoiceNumber ?: "—")
        InfoRow("Customer", invoice.customerName)
        InfoRow("Issue date", invoice.issueDate ?: "—")
        InfoRow("Due date", invoice.dueDate)
        InfoRow("Invoice total", invoice.total.display(invoice.currency))
        InfoRow("Remaining invoice balance", invoice.amountDue.display(invoice.currency), true)
        InfoRow("Payment status", L(paymentStatusLabel))
        if (invoice.isOverdue) Badge("Overdue")
    }
}
