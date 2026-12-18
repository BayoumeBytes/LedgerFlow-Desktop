package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.app.LedgerTheme
import org.bayoumebytes.ledgerflow.app.LocalArabic
import org.bayoumebytes.ledgerflow.core.preferences.ThemeChoice
import org.bayoumebytes.ledgerflow.core.ui.*

/** Display values only. Missing server fields stay unknown. */
internal data class InvoiceDocumentState(
    val companyName: String = "—",
    val companyAddress: String = "—",
    val companyEmail: String = "—",
    val companyPhone: String = "—",
    val number: String = "—",
    val customerName: String = "—",
    val customerAddress: String = "—",
    val customerPhone: String? = null,
    val description: String? = null,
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
    val credited: String? = null,
    val netTotal: String? = null,
)

@Composable
internal fun InvoiceDocument(document: InvoiceDocumentState) {
    LedgerTheme(ThemeChoice.Light, LocalArabic.current) {
        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        document.companyName,
                        style = RecordTextStyle,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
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
                    Text(L("INVOICE"), fontSize = 11.sp, color = Muted, letterSpacing = if (LocalArabic.current) 0.sp else 2.sp)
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
            Text(L("BILL TO"), fontSize = 9.sp, color = Muted, letterSpacing = if (LocalArabic.current) 0.sp else 1.sp)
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
            document.customerPhone?.let { Text(it, style = LtrRecordTextStyle, fontSize = 11.sp, color = Muted) }
            Spacer(Modifier.height(12.dp))
            InfoRow("Issue date", document.issueDate)
            InfoRow("Due date", document.dueDate)
            document.description?.let { Text(it, style = RecordTextStyle, fontSize = 12.sp, color = Muted) }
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
            document.credited?.let { InfoRow("Credited amount", it) }
            document.netTotal?.let { InfoRow("Net invoice total", it, true) }
            InfoRow("Payments received", document.paid)
            InfoRow("Remaining invoice balance", document.remaining, true)
            HorizontalDivider(
                Modifier.padding(vertical = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(L("Notes"), fontSize = 11.sp, color = Muted, fontWeight = FontWeight.SemiBold)
            Text(
                document.notes.ifBlank { "—" },
                style = RecordTextStyle,
                fontSize = 11.sp,
                color = Muted,
                modifier = Modifier.padding(top = 10.dp),
            )
            if (document.footer.isNotBlank() && document.footer != "—") {
                Text(
                    document.footer,
                    style = RecordTextStyle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 22.dp),
                )
            }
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
        document.credited?.let { InfoRow("Credited amount", it) }
        document.netTotal?.let { InfoRow("Net invoice total", it) }
        InfoRow("Payment received", document.paid)
        InfoRow("Remaining invoice balance", document.remaining)
        HorizontalDivider()
        InfoRow("Current balance · الرصيد الحالي", document.currentBalance, true)
    }
}
