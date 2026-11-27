package org.example.ktckmp.features.customers.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.ktckmp.app.L
import org.example.ktckmp.core.network.ApiClient
import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.customers.data.CustomerRepository

@Composable
fun CreateCustomerRoute(onSaved: () -> Unit, onBusy: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope) {
        CreateCustomerPresenter(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    SideEffect { onBusy(state.saving) }
    DisposableEffect(Unit) { onDispose { onBusy(false) } }
    CustomerEditorForm(state, presenter::update, save = { presenter.save(onSaved) })
}

@Composable
internal fun CustomerEditorForm(state: CreateCustomerState, update: (CreateCustomerState) -> Unit, save: () -> Unit, allowOpeningBalance: Boolean = true) {
    CustomerInput("Customer name", state.name, { update(state.copy(name = it)) }, !state.saving && !state.locked)
    CustomerInput("Email (optional)", state.email, { update(state.copy(email = it)) }, !state.saving && !state.locked)
    CustomerInput("Phone", state.phone, { update(state.copy(phone = it)) }, !state.saving && !state.locked)
    CustomerInput("Address", state.addressLine, { update(state.copy(addressLine = it)) }, !state.saving && !state.locked, singleLine = false)
    CustomerInput("City", state.city, { update(state.copy(city = it)) }, !state.saving && !state.locked)
    if (allowOpeningBalance) Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(state.includeOpeningBalance, { update(state.copy(includeOpeningBalance = it)) }, enabled = !state.saving && !state.locked)
        Text(L("Add an opening balance"))
    }
    if (allowOpeningBalance && state.includeOpeningBalance) Panel(Modifier.fillMaxWidth()) {
        Text(L("Existing debt or credit from before using this app. This is not an invoice."), color = Muted)
        CustomerInput("Opening balance", state.openingAmount, { update(state.copy(openingAmount = it)) }, !state.saving && !state.locked)
        if (state.saving || state.locked) {
            InfoRow("Currency", state.openingCurrency)
            InfoRow("Balance direction", L(if (state.openingDirection == "DEBIT") "Customer owes us" else "We owe the customer"))
        } else {
            SelectField("Currency", state.openingCurrency, listOf("USD", "LBP"), { update(state.copy(openingCurrency = listOf("USD", "LBP")[it])) })
            val directions = listOf("Customer owes us", "We owe the customer")
            SelectField("Balance direction", directions[if (state.openingDirection == "DEBIT") 0 else 1], directions, {
                update(state.copy(openingDirection = if (it == 0) "DEBIT" else "CREDIT"))
            })
        }
        CustomerInput("Effective date · YYYY-MM-DD (optional)", state.effectiveDate, { update(state.copy(effectiveDate = it)) }, !state.saving && !state.locked)
        Text(L("Leave the date blank to use the customer's UTC creation date."), color = Muted)
        CustomerInput("Reference", state.reference, { update(state.copy(reference = it)) }, !state.saving && !state.locked)
        CustomerInput("Notes", state.openingNotes, { update(state.copy(openingNotes = it)) }, !state.saving && !state.locked, singleLine = false)
    }
    ErrorText(state.error)
    if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (state.locked && !state.saving) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
    Action("Save customer", save, enabled = !state.saving)
}

@Composable
private fun CustomerInput(
    label: String, value: String, change: (String) -> Unit, enabled: Boolean,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value, change, label = { Text(L(label)) }, modifier = Modifier.fillMaxWidth(),
        enabled = enabled, singleLine = singleLine, minLines = if (singleLine) 1 else 3,
    )
}
