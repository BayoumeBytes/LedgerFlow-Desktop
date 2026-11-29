package org.bayoumebytes.ledgerflow.features.customers.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.CustomerDetail(editor: Editor, s: DemoState, edit: (Editor) -> Unit, statement: (Int) -> Unit) {
    s.customers
        .firstOrNull { it.id == editor.id }
        ?.let { c ->
            CustomerProfile(
                name = c.name, email = c.email, phone = c.phone, address = c.address,
                openingBalance = money(c.opening), currentBalance = money(s.balance(c.id)),
            )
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
}
