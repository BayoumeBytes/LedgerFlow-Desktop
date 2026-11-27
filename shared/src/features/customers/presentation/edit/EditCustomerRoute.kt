package org.example.ktckmp.features.customers.presentation.edit

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.ktckmp.core.network.ApiClient
import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.features.customers.data.CustomerRepository
import org.example.ktckmp.features.customers.data.dto.CustomerDto

@Composable
fun EditCustomerRoute(customer: CustomerDto, onSaved: (CustomerDto) -> Unit, onBusy: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(customer.id, scope) {
        EditCustomerPresenter(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), customer, scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    SideEffect { onBusy(state.saving) }
    DisposableEffect(Unit) { onDispose { onBusy(false) } }
    CustomerEditorForm(state, presenter::update, save = { presenter.save(onSaved) }, allowOpeningBalance = false)
}
