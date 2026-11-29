package org.bayoumebytes.ledgerflow.features.products.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto

@Composable
fun ProductEditorDialog(product: ProductListItemDto? = null, close: () -> Unit, onSaved: (ProductListItemDto) -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(product?.id, scope) { ProductEditorPresenter(ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL), product, scope) }
    val state by presenter.state.collectAsStateWithLifecycle()
    FormDialog(if (product == null) "Add product" else "Edit product", close, dismissEnabled = !state.saving) {
        ProductInput("Product name", state.name, { presenter.update(state.copy(name = it)) }, !state.saving && !state.locked)
        ProductInput("SKU", state.sku, { presenter.update(state.copy(sku = it)) }, !state.saving && !state.locked)
        ProductInput("Category", state.category, { presenter.update(state.copy(category = it)) }, !state.saving && !state.locked)
        ProductInput("Unit", state.unit, { presenter.update(state.copy(unit = it)) }, !state.saving && !state.locked)
        if (state.saving || state.locked) InfoRow("Currency", state.currency)
        else SelectField("Currency", state.currency, listOf("USD", "LBP"), { presenter.update(state.copy(currency = listOf("USD", "LBP")[it])) })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProductInput("Selling price", state.price, { presenter.update(state.copy(price = it)) }, !state.saving && !state.locked, Modifier.weight(1f))
            ProductInput("Cost", state.cost, { presenter.update(state.copy(cost = it)) }, !state.saving && !state.locked, Modifier.weight(1f))
        }
        ProductInput("Low-stock threshold", state.threshold, { presenter.update(state.copy(threshold = it)) }, !state.saving && !state.locked)
        Text(L("Leave cost or threshold blank to clear it."), color = Muted)
        ProductInput("Description", state.description, { presenter.update(state.copy(description = it)) }, !state.saving && !state.locked)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(state.active, { presenter.update(state.copy(active = it)) }, enabled = !state.saving && !state.locked)
            Text(L(if (state.active) "Active" else "Archived"), Modifier.padding(start = 12.dp))
        }
        Text(L("Stock is changed through adjustments. Historical invoice prices and descriptions remain unchanged."), color = Muted)
        ErrorText(state.error)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.locked && !state.saving) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
        Action("Save product", { presenter.save(onSaved) }, enabled = !state.saving)
    }
}

@Composable
private fun ProductInput(label: String, value: String, change: (String) -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    OutlinedTextField(value, change, label = { Text(L(label)) }, modifier = modifier.fillMaxWidth(), enabled = enabled, singleLine = true)
}
