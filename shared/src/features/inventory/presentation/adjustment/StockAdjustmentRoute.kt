package org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.inventory.data.InventoryRepository
import org.bayoumebytes.ledgerflow.features.inventory.presentation.colorLabel
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.presentation.selection.ProductSelector

@Composable
fun StockAdjustmentDialog(
    initialProduct: ProductListItemDto? = null,
    close: () -> Unit,
    onSaved: () -> Unit,
    allowNegativeStock: Boolean? = null,
    initialVariantId: String? = null,
) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope, initialProduct?.id, initialVariantId) {
        StockAdjustmentPresenter(InventoryRepository(ApiClient.httpClient, ApiConfig.BASE_URL), ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope, initialProduct, allowNegativeStock, initialVariantId)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val picker by presenter.picker.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.start() }
    LaunchedEffect(presenter, allowNegativeStock) { presenter.setAllowNegativeStock(allowNegativeStock) }
    FormDialog("Adjust stock", close, dismissEnabled = !state.saving) {
        ProductSelector(
            enabled = !state.locked, label = "Product", state = picker,
            onOpen = presenter.picker::ensureLoaded, onSearch = presenter::searchProduct,
            onSelect = presenter::selectProduct, onLoadMore = presenter.picker::loadMore, onRetry = presenter.picker::retry,
        )
        if (state.stockLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.isColorProduct) {
            val options = state.variantOptions
            when {
                options.isEmpty() -> Text(L("This product has no active color variants."), color = Muted)
                state.locked -> InfoRow("Color", state.row?.colorLabel() ?: "—")
                else -> SelectField("Color", state.row?.colorLabel() ?: "Select a color.", options.map { it.colorLabel() },
                    { options[it].variant?.id?.let(presenter::selectVariant) })
            }
        }
        InfoRow("Current stock", state.row?.quantity?.toString() ?: "—")
        TextButton(presenter::refreshStock, enabled = picker.selected != null && !state.locked && !state.stockLoading) { Text(L("Refresh current stock")) }
        OutlinedTextField(state.quantity, { presenter.update(state.copy(quantity = it)) }, label = { Text(L("Quantity change · e.g. 10 or -2")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked, singleLine = true)
        when {
            state.reasonsLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.reasons.isEmpty() -> TextButton(presenter::loadReasons, enabled = !state.saving) { Text(L("Retry adjustment reasons")) }
            state.locked -> InfoRow("Adjustment reason", L(stockReasonLabel(state.reason)))
            else -> SelectField("Adjustment reason", stockReasonLabel(state.reason), state.reasons.map(::stockReasonLabel), { presenter.update(state.copy(reason = state.reasons[it])) })
        }
        OutlinedTextField(state.notes, { presenter.update(state.copy(notes = it)) }, label = { Text(L("Notes")) }, modifier = Modifier.fillMaxWidth(), enabled = !state.locked, minLines = 2)
        ErrorText(state.error)
        if (state.locked && !state.saving) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        Action("Confirm adjustment", { presenter.submit(onSaved) }, enabled = !state.saving && !state.stockLoading && !state.reasonsLoading)
    }
}
