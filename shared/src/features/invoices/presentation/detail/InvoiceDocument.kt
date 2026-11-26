package org.example.ktckmp.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.L
import org.example.ktckmp.app.LedgerTheme
import org.example.ktckmp.core.model.ThemeChoice
import org.example.ktckmp.core.ui.*

/** Display values only. Missing server fields stay unknown instead of becoming demo data. */
internal data class InvoiceDocumentState(
    val companyName: String = "—",
    val companyAddress: String = "—",
    val companyEmail: String = "—",
    val companyPhone: String = "—",
    val number: String = "—",
    val customerName: String = "—",
    val customerAddress: String = "—",
    val issueDate: String = "—",
    val dueDate: String = "—",
    val lines: List<List<String>> = listOf(listOf("—", "—", "—", "—")),
    val subtotal: String = "—",
    val discount: String = "—",
    val tax: String = "—",
    val total: String = "—",
    val paid: String = "—",
    val remaining: String = "—",
    val terms: String = "—",
    val notes: String = "—",
    val footer: String = "—",
    val previousBalance: String = "—",
    val currentBalance: String = "—",
)

@Composable
internal fun InvoiceDocument(document: InvoiceDocumentState) {
    LedgerTheme(ThemeChoice.Light) {
        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        document.companyName,
                        style = RecordTextStyle,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = Teal,
                    )
                    Text(
                        document.companyAddress,
                        style = RecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        document.companyEmail,
                        style = LtrRecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                    )
                    Text(
                        document.companyPhone,
                        style = LtrRecordTextStyle,
                        fontSize = 10.sp,
                        color = Muted,
                    )
                }
                Column {
                    Text(L("INVOICE"), fontSize = 11.sp, color = Muted, letterSpacing = 2.sp)
                    Text(
                        document.number,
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
                document.customerName,
                style = RecordTextStyle,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                document.customerAddress,
                style = RecordTextStyle,
                fontSize = 11.sp,
                color = Muted,
            )
            Spacer(Modifier.height(12.dp))
            InfoRow("Issue date", document.issueDate)
            InfoRow("Due date", document.dueDate)
            Spacer(Modifier.height(18.dp))
            DataTable(
                listOf("Description", "Quantity", "Unit price", "Amount"),
                document.lines,
                null,
            )
            Spacer(Modifier.height(16.dp))
            InfoRow("Subtotal", document.subtotal)
            InfoRow("Discount", document.discount)
            InfoRow("Tax", document.tax)
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            InfoRow("Invoice total", document.total, true)
            InfoRow("Payments received", document.paid)
            InfoRow("Remaining invoice balance", document.remaining, true)
            Spacer(Modifier.height(20.dp))
            Text(L("Payment terms") + ": " + document.terms, fontSize = 11.sp, color = Muted)
            if (document.notes.isNotBlank())
                Text(
                    document.notes,
                    fontSize = 11.sp,
                    color = Muted,
                    modifier = Modifier.padding(top = 10.dp),
                )
            Text(
                document.footer,
                fontSize = 11.sp,
                color = Teal,
                modifier = Modifier.padding(top = 22.dp),
            )
        }
    }
}

@Composable
internal fun InvoiceBalanceSummary(document: InvoiceDocumentState) {
    Panel {
        InfoRow(
            "Previous customer balance",
            document.previousBalance,
        )
        InfoRow("Invoice total", document.total)
        InfoRow("Payment received", document.paid)
        InfoRow("Remaining invoice balance", document.remaining)
        HorizontalDivider()
        InfoRow("Current balance · الرصيد الحالي", document.currentBalance, true)
    }
}
