package org.example.ktckmp.features.customers.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.ktckmp.app.L
import org.example.ktckmp.core.network.ApiClient
import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.customers.data.CustomerRepository
import org.example.ktckmp.features.customers.data.dto.CustomerDto
import org.example.ktckmp.features.customers.presentation.customerValue
import org.example.ktckmp.features.customers.presentation.displayAddress

@Composable
fun ServerCustomerDetailDialog(customerId: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(customerId, scope) {
        CustomerDetailPresenter(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.load(customerId) }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    CustomerDetailDialog(state, retry = { presenter.load(customerId) }, close = close)
}

@Composable
private fun CustomerDetailDialog(state: CustomerDetailState, retry: () -> Unit, close: () -> Unit) {
    FormDialog("Customer", close) {
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                ErrorText(state.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            state.customer != null -> CustomerDetailContent(state.customer)
        }
    }
}

@Composable
private fun CustomerDetailContent(customer: CustomerDto) {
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
