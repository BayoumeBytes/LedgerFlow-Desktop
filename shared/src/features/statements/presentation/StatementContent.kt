package org.bayoumebytes.ledgerflow.features.statements.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

val statementCustomer = mutableStateOf(1)

@Composable
fun Statement(s: DemoState, from: String, to: String) {
    val selected = statementCustomer.value
    val c = s.customers.firstOrNull { it.id == selected } ?: s.customers.first()
    val all = s.entries(c.id)
    val opening = c.opening + all.filter { it.date < from }.sumOf { it.debit - it.credit }
    val entries = all.filter { it.date in from..to }
    var running = opening
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        SelectField(
            "Customer",
            c.name,
            s.customers.map { it.name },
            { statementCustomer.value = s.customers[it].id },
        )
        Panel {
            SectionLabel("Account statement · كشف حساب")
            Text(c.name, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                c.address,
                fontSize = 12.sp,
                color = Muted,
                modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
            )
            InfoRow("Opening balance", money(opening), true)
            val rows =
                entries.map {
                    running += it.debit - it.credit
                    listOf(
                        it.date,
                        it.reference,
                        it.type,
                        if (it.debit == 0L) "—" else money(it.debit),
                        if (it.credit == 0L) "—" else money(it.credit),
                        money(running),
                    )
                }
            DataTable(
                listOf("Date", "Reference", "Type", "Debit", "Credit", "Running balance"),
                rows,
                {},
            )
            InfoRow("Closing balance", money(running), true)
            Text(
                L("Opening balance includes transactions before the selected start date."),
                fontSize = 10.sp,
                color = Muted,
            )
        }
    }
}
