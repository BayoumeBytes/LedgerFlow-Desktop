package org.bayoumebytes.ledgerflow.features.reports.presentation

import androidx.compose.material3.MaterialTheme
import org.bayoumebytes.ledgerflow.core.model.addDecimalStrings
import org.bayoumebytes.ledgerflow.core.model.isPositiveDecimal
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.reports.data.dto.ReportsDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

@Composable
internal fun Reports(state: ReportsState) {
    val report = state.report ?: return
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.error != null) ErrorText(state.error)
        Text(
            "${report.period.from} – ${report.period.to} · ${report.period.timeZone}",
            style = LtrRecordTextStyle,
            color = Muted,
            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
        )
        Panel {
            SectionLabel("Sales report")
            InfoRow("Invoiced sales", report.sales.invoicedSales.reportAmounts(), true)
            InfoRow("Posted invoice count", report.sales.postedInvoiceCount.toString())
            Text(
                L("Sales are calculated by the server from posted invoices in the selected period."),
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                color = Muted,
            )
        }
        Panel {
            SectionLabel("Outstanding receivables")
            Text(
                L("Current balances for customers who owe your company."),
                color = Muted,
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            when {
                state.receivablesError != null -> {
                    ErrorText(state.receivablesError)
                    Text(L("Receivables could not be loaded."), color = Muted)
                }
                state.receivablesCustomers == null -> CircularProgressIndicator()
                else -> {
                    val owing = state.receivablesCustomers.filter { it.currentBalance?.let { balance -> isPositiveDecimal(balance.amount) } == true }
                    val totals = owing.fold(emptyMap<String, String>()) { result, customer ->
                        val balance = customer.currentBalance ?: return@fold result
                        val currency = balance.currency ?: return@fold result
                        val amount = balance.amount ?: return@fold result
                        result + (currency to addDecimalStrings(result[currency] ?: "0", amount))
                    }
                    if (owing.isEmpty()) {
                        Text(L("No outstanding receivables."), color = Muted)
                    } else {
                        DataTable(
                            listOf("Customer", "Current balance"),
                            owing.map { customer ->
                                listOf(
                                    customer.name?.takeIf { it.isNotBlank() } ?: customer.id,
                                    customer.currentBalance?.let { balance ->
                                        val amount = balance.amount ?: "—"
                                        val currency = balance.currency
                                        if (currency == null) amount else amount.display(currency)
                                    } ?: "—",
                                )
                            },
                            null,
                        )
                    }
                    InfoRow("Total receivables", totals.reportAmounts(), true)
                    InfoRow("Customers with balances due", owing.size.toString())
                }
            }
        }
        Panel {
            SectionLabel("Collections report")
            if (report.collections.methods.isEmpty()) {
                Text(L("No payments received in this period."), color = Muted)
            } else {
                DataTable(
                    listOf("Method", "Payments received"),
                    report.collections.methods.map { method ->
                        listOf(method.method.reportMethodLabel(), method.paymentsReceived.reportAmounts())
                    },
                    null,
                )
            }
            InfoRow("Total collections", report.collections.totalReceived.reportAmounts(), true)
            InfoRow("Payment count", report.collections.paymentCount.toString())
        }
        Panel {
            SectionLabel("Expense summary")
            if (report.expenses.categories.isEmpty()) {
                Text(L("No expenses recorded in this period."), color = Muted)
            } else {
                DataTable(
                    listOf("Category", "Amount"),
                    report.expenses.categories.map { listOf(it.category, it.amount.reportAmounts()) },
                    null,
                )
            }
            InfoRow("Total expenses", report.expenses.totalExpenses.reportAmounts(), true)
            InfoRow("Expense count", report.expenses.expenseCount.toString())
        }
        Panel {
            SectionLabel("Inventory valuation")
            val cost = report.inventory.currentStockAtCost ?: report.inventory.knownStockAtCost
            InfoRow("Current stock at catalogue cost", cost.reportAmounts(), true)
            InfoRow("Current stock at selling price", report.inventory.currentStockAtSellingPrice.reportAmounts())
            InfoRow("Stocked products", report.inventory.stockedProductCount.toString())
            if (report.inventory.missingStockCostCount > 0) {
                Text(
                    L("Some stock values are unavailable because product costs are missing.") +
                        " ${report.inventory.missingStockCostCount}",
                    fontSize = MaterialTheme.typography.bodySmall.fontSize,
                    color = Muted,
                )
            }
            Text(
                L("Current inventory valuation is a snapshot, not an accounting profit calculation."),
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                color = Muted,
            )
        }
    }
}

private fun Map<String, String>.reportAmounts(): String = entries
    .sortedWith(compareBy<Map.Entry<String, String>> { if (it.key == "USD") 0 else 1 }.thenBy { it.key })
    .joinToString(" · ") { (currency, amount) -> amount.display(currency) }
    .ifBlank { "—" }

private fun String.reportMethodLabel(): String = when (this) {
    "CASH" -> "Cash"
    "BANK_TRANSFER" -> "Bank transfer"
    "CARD" -> "Card"
    "OTHER" -> "Other"
    else -> this
}
