package org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.inventory.data.InventoryRepository
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.AdjustInventoryRequest
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.presentation.selection.ProductPicker
import kotlin.random.Random

class StockAdjustmentPresenter(
    private val inventory: InventoryRepository,
    products: ProductRepository,
    private val scope: CoroutineScope,
    initialProduct: ProductListItemDto? = null,
    allowNegativeStock: Boolean? = null,
    initialVariantId: String? = null,
) {
    val picker = ProductPicker(products, scope, stockTrackedOnly = true, initialProduct = initialProduct)
    private var negativeStockAllowed = allowNegativeStock
    private val mutableState = MutableStateFlow(StockAdjustmentState(allowNegativeStock = allowNegativeStock, selectedVariantId = initialVariantId))
    val state = mutableState.asStateFlow()
    private var stockRequest: Job? = null
    private var key = newKey()
    private var completed = false

    fun start() {
        loadReasons()
        picker.state.value.selected?.let { selectProduct(it) }
    }

    fun loadReasons() {
        mutableState.value = mutableState.value.copy(reasonsLoading = true)
        scope.launch {
            try {
                val reasons = inventory.getReasons()
                mutableState.value = mutableState.value.copy(reasonsLoading = false, reasons = reasons, reason = if ("OTHER" in reasons) "OTHER" else reasons.firstOrNull().orEmpty())
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.value = mutableState.value.copy(reasonsLoading = false, error = "Could not load adjustment reasons.") }
        }
    }

    fun update(form: StockAdjustmentState) {
        val current = mutableState.value
        if (!current.locked) mutableState.value = current.copy(quantity = form.quantity, reason = form.reason, notes = form.notes, error = null)
    }

    fun setAllowNegativeStock(value: Boolean?) {
        if (negativeStockAllowed == value) return
        negativeStockAllowed = value
        mutableState.value = mutableState.value.copy(allowNegativeStock = value)
    }
    fun searchProduct(input: String) {
        if (mutableState.value.locked) return
        picker.search(input)
        stockRequest?.cancel()
        mutableState.value = mutableState.value.copy(balance = null, stockLoading = false, error = null, selectedVariantId = null)
    }

    fun selectProduct(product: ProductListItemDto) {
        if (mutableState.value.locked) return
        if (picker.state.value.selected?.id != product.id) mutableState.value = mutableState.value.copy(selectedVariantId = null)
        picker.select(product)
        refreshStock()
    }

    fun selectVariant(id: String) {
        if (!mutableState.value.locked) mutableState.value = mutableState.value.copy(selectedVariantId = id, error = null)
    }

    fun refreshStock() {
        if (mutableState.value.locked) return
        val product = picker.state.value.selected ?: return
        stockRequest?.cancel()
        mutableState.value = mutableState.value.copy(stockLoading = true, balance = null, error = null)
        stockRequest = scope.launch {
            try {
                val balance = inventory.getBalance(product.id)
                mutableState.value = mutableState.value.copy(stockLoading = false, balance = balance)
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.value = mutableState.value.copy(stockLoading = false, error = "Could not load current stock.") }
        }
    }

    fun submit(onSaved: () -> Unit) {
        val form = mutableState.value
        if (form.saving || completed) return
        val product = picker.state.value.selected
        val error = form.validationError(product?.id)
        if (error != null) { mutableState.value = form.copy(error = error); return }
        val body = AdjustInventoryRequest(product!!.id, form.change!!, form.reason, form.row!!.quantity, form.notes.trim().takeIf { it.isNotEmpty() }, form.row!!.variant?.id)
        mutableState.value = form.copy(saving = true, locked = true, error = null)
        scope.launch {
            try {
                inventory.adjust(body, key)
                completed = true
                mutableState.value = mutableState.value.copy(saving = false)
                onSaved()
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val editable = e is ApiHttpException && e.statusCode in 400..499
                if (editable) key = newKey()
                mutableState.value = mutableState.value.copy(saving = false, locked = !editable, error = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not adjust stock.")
            }
        }
    }

    private fun newKey(): String = List(32) { Random.nextInt(16).toString(16) }.joinToString("")
}
