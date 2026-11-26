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

/** Preview of the already-loaded legacy row. This deliberately does not refetch a v1 detail. */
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
        InfoRow("Invoice", invoice.invoiceNumber)
        InfoRow("Customer", invoice.client.fullName)
        InfoRow("Phone", invoice.client.phone)
        InfoRow("Issue date", invoice.issued)
        InfoRow("Description", invoice.description)
        InfoRow("Quantity", invoice.quantity.toString())
        InfoRow("Amount", invoice.lineTotal.display(invoice.currency))
        InfoRow("Payment status", L(paymentStatusLabel))
    }
}
