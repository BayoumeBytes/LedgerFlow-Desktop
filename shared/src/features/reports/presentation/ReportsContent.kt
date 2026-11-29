package org.bayoumebytes.ledgerflow.features.reports.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun Reports(s: DemoState, from: String, to: String) {
    val invoices = s.invoices.filter { it.lifecycle != Lifecycle.Draft && it.issued in from..to }
    val sales =
        invoices.sumOf { it.total } -
                s.invoices
                    .filter { it.lifecycle == Lifecycle.Void && it.voidDate in from..to }
                    .sumOf { it.total }
    val collected = s.payments.filter { it.date in from..to }
    val expenses = s.expenses.filter { it.date in from..to }
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Panel {
            SectionLabel("Sales report")
            InfoRow("Invoiced sales", money(sales), true)
            InfoRow("Posted invoice count", invoices.size.toString())
            Text(
                L("Sales include posted invoices less reversals in the selected period."),
                fontSize = 11.sp,
                color = Muted,
            )
        }
        Panel {
            SectionLabel("Collections report")
            DataTable(
                listOf("Method", "Payments received"),
                listOf("Cash", "Bank transfer", "Card").map { m ->
                    listOf(m, money(collected.filter { it.method == m }.sumOf { it.amount }))
                },
                {},
            )
            InfoRow("Total collections", money(collected.sumOf { it.amount }), true)
        }
        Panel {
            SectionLabel("Outstanding receivables")
            Text(
                L("As of demo today · opening balances included"),
                color = Muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            val customers = s.customers.filter { s.balance(it.id) > 0 }
            DataTable(
                listOf("Customer", "Current balance"),
                customers.map { listOf(it.name, money(s.balance(it.id))) },
                {},
            )
            InfoRow("Total receivables", money(customers.sumOf { s.balance(it.id) }), true)
        }
        Panel {
            SectionLabel("Expense summary")
            DataTable(
                listOf("Category", "Amount"),
                expenses
                    .groupBy { it.category }
                    .map { (category, items) ->
                        listOf(category, money(items.sumOf { it.amount }))
                    },
                {},
            )
            InfoRow("Total expenses", money(expenses.sumOf { it.amount }), true)
        }
        Panel {
            SectionLabel("Inventory valuation")
            InfoRow(
                "Current stock at catalogue cost",
                money(s.products.sumOf { it.stock * it.cost }),
                true,
            )
            Text(
                L(
                    "Current snapshot, including archived stock. Simplified catalogue cost; no FIFO, tax accounting or profit calculation."
                ),
                fontSize = 11.sp,
                color = Muted,
            )
        }
    }
}
