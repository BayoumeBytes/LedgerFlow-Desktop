package org.bayoumebytes.ledgerflow.features.invoices.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.isValidDate
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceListQuery

@Composable
internal fun InvoiceFilters(query: InvoiceListQuery, update: (InvoiceListQuery) -> Unit) {
    var showFilters by remember { mutableStateOf(false) }
    val tabs = listOf("All lifecycles", "DRAFT", "ISSUED", "VOIDED", "Overdue")
    val statuses = listOf("", "DRAFT", "ISSUED", "VOIDED", "")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        items(tabs) { label ->
            val index = tabs.indexOf(label)
            FilterChip(
                selected = if (index == 4) query.overdue else !query.overdue && query.status == statuses[index],
                onClick = { update(query.copy(status = statuses[index], overdue = index == 4)) },
                label = { Text(L(label)) },
            )
        }
        item {
            FilterChip(
                selected = query.includeArchived,
                onClick = { update(query.copy(includeArchived = !query.includeArchived)) },
                label = { Text(L("Archived")) },
            )
        }
        item {
            FilterChip(
                selected = query.includeVoided,
                onClick = { update(query.copy(includeVoided = !query.includeVoided)) },
                label = { Text(L("Show voided")) },
            )
        }
        item { OutlinedButton({ showFilters = true }) { Text(L("Filter")) } }
    }
    if (showFilters) FormDialog("Filter", { showFilters = false }) {
        var payment by remember { mutableStateOf(query.paymentStatus) }
        var customer by remember { mutableStateOf(query.customerName) }
        var from by remember { mutableStateOf(query.issueFrom) }
        var to by remember { mutableStateOf(query.issueTo) }
        val paymentLabels = listOf("All payment statuses", "Unpaid", "Partially paid", "Paid", "Credited")
        val paymentValues = listOf("", "UNPAID", "PARTIALLY_PAID", "PAID", "CREDITED")
        SelectField("Payment status", paymentLabels[paymentValues.indexOf(payment).coerceAtLeast(0)], paymentLabels, { payment = paymentValues[it] })
        Field("Customer", customer, { customer = it })
        SectionLabel("Date range")
        Field("From · YYYY-MM-DD", from, { from = it })
        Field("To · YYYY-MM-DD", to, { to = it })
        val valid = (from.isBlank() || isValidDate(from)) && (to.isBlank() || isValidDate(to)) &&
            (from.isBlank() || to.isBlank() || from <= to)
        ErrorText(if (valid) null else "Enter a valid date range.")
        OutlinedButton(
            enabled = valid,
            onClick = {
                update(query.copy(paymentStatus = payment, customerName = customer.trim(), issueFrom = from.trim(), issueTo = to.trim()))
                showFilters = false
            },
        ) { Text(L("Apply filters")) }
    }
}
