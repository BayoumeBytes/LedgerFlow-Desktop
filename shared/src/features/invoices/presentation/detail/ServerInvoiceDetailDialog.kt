package org.example.ktckmp.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.core.ui.ApiMoneyFormatting.display
import org.example.ktckmp.features.invoices.data.dto.InvoiceListItemDto
import org.example.ktckmp.features.invoices.presentation.invoiceLifecycleLabel
import org.example.ktckmp.features.invoices.presentation.invoicePaymentLabel

/** Uses the same document layout as demo invoices, with dashes for absent API fields. */
@Composable
fun ServerInvoiceDetailDialog(
    invoice: InvoiceListItemDto,
    close: () -> Unit,
    companyName: String = "—",
) {
    FormDialog("Invoice", close) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Badge(invoiceLifecycleLabel(invoice.status))
            if (invoice.status == "ISSUED") Badge(invoicePaymentLabel(invoice.paymentStatus))
            if (invoice.isOverdue) Badge("Overdue")
        }
        val document = invoice.toDocumentState(companyName)
        InvoiceDocument(document)
        InvoiceBalanceSummary(document)
    }
}

/** Map only known fields; totals are never converted to demo cents or recomputed. */
internal fun InvoiceListItemDto.toDocumentState(companyName: String = "—") = InvoiceDocumentState(
    companyName = companyName,
    number = invoiceNumber ?: "—",
    customerName = customerName,
    issueDate = issueDate ?: "—",
    dueDate = dueDate,
    total = total.display(currency),
    remaining = amountDue.display(currency),
)
