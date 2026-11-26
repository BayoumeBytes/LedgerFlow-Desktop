package org.example.ktckmp.features.customers.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.example.ktckmp.app.L
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.customers.data.dto.CustomerDto
import org.example.ktckmp.features.customers.presentation.customerValue
import org.example.ktckmp.features.customers.presentation.displayAddress

@Composable
fun ServerCustomerDetailDialog(customer: CustomerDto, close: () -> Unit) {
    FormDialog("Customer", close) {
        CustomerProfile(
            name = customer.name.customerValue(), email = customer.email.customerValue(),
            phone = customer.phone.customerValue(), address = customer.displayAddress(),
        )
        // Remote UUIDs must never be passed to the local demo editor's integer IDs.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("Edit customer", {}, false, enabled = false)
            Action("View statement", {}, false, enabled = false)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("New invoice", {}, enabled = false)
            Action("Record payment", {}, false, enabled = false)
        }
        Text(L("Customer actions are not connected yet."), color = Muted)
        SectionLabel("Related invoices")
        DataTable(
            listOf("Invoice", "Date", "Total", "Lifecycle"),
            listOf(listOf("—", "—", "—", "—")), null,
        )
        SectionLabel("Related payments")
        DataTable(listOf("Payment", "Date", "Amount"), listOf(listOf("—", "—", "—")), null)
    }
}
