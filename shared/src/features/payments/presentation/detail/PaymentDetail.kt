package org.bayoumebytes.ledgerflow.features.payments.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.PaymentDetail(editor: Editor, s: DemoState) {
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
