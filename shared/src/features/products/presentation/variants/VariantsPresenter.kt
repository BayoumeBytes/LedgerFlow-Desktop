package org.bayoumebytes.ledgerflow.features.products.presentation.variants

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.isDefiniteRejection
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.features.colors.data.ColorRepository
import org.bayoumebytes.ledgerflow.features.colors.data.dto.ColorDto
import org.bayoumebytes.ledgerflow.features.products.data.ProductVariantRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductVariantDto

class VariantsPresenter(
    private val variants: ProductVariantRepository,
    private val colors: ColorRepository,
    private val productId: String,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(VariantsState())
    val state = mutableState.asStateFlow()
    private var listRequest: Job? = null
    private var colorRequest: Job? = null
    private var key = newIdempotencyKey()
    private var lastSubmission: Any? = null

    fun load(page: Int = state.value.page) {
        if (page !in 1..100_000) return
        listRequest?.cancel()
        mutableState.update { it.copy(page = page, loading = true, error = null) }
        listRequest = scope.launch {
            try {
                val result = variants.getVariants(productId, page = page, includeArchived = state.value.includeArchived)
                ensureActive()
                mutableState.update { it.copy(loading = false, result = result) }
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.update { it.copy(loading = false, error = e.serverMessage("Could not load variants.")) }
            }
        }
    }

    fun showArchived(include: Boolean) {
        mutableState.update { it.copy(includeArchived = include) }
        load(1)
    }

    fun setActive(variant: ProductVariantDto, active: Boolean, onChanged: () -> Unit) {
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, actionError = null) }
        scope.launch {
            try {
                if (active) variants.unarchive(productId, variant.id) else variants.archive(productId, variant.id)
                mutableState.update { it.copy(saving = false) }
                load()
                onChanged()
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.update { it.copy(saving = false, actionError = e.serverMessage("Could not change the variant.")) }
            }
        }
    }

    fun startAdding() { mutableState.update { it.copy(rows = listOf(VariantFormRow()), formError = null, bulkResult = null, pickingRow = null) } }
    fun addRow() { if (state.value.rows.size < 500) mutableState.update { it.copy(rows = it.rows + VariantFormRow()) } }
    fun removeRow(index: Int) { if (state.value.rows.size > 1) mutableState.update { it.copy(rows = it.rows.filterIndexed { i, _ -> i != index }, pickingRow = null) } }
    fun updateRow(index: Int, row: VariantFormRow) {
        mutableState.update { it.copy(rows = it.rows.mapIndexed { i, old -> if (i == index) row else old }, formError = null) }
    }

    fun pickColor(index: Int) {
        mutableState.update { it.copy(pickingRow = index, colorQuery = "", colorMatches = emptyList()) }
        searchColors("")
    }

    fun searchColors(query: String) {
        colorRequest?.cancel()
        mutableState.update { it.copy(colorQuery = query, colorError = null) }
        colorRequest = scope.launch {
            delay(if (query.isEmpty()) 0L else 300L)
            try {
                val matches = colors.getColors(query, pageSize = 10).data
                ensureActive()
                mutableState.update { it.copy(colorMatches = matches) }
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.update { it.copy(colorError = e.serverMessage("Could not load colors.")) }
            }
        }
    }

    fun chooseColor(color: ColorDto) {
        val index = state.value.pickingRow ?: return
        val row = state.value.rows.getOrNull(index) ?: return
        updateRow(index, row.copy(colorId = color.id, colorCode = color.code, colorName = color.name))
        mutableState.update { it.copy(pickingRow = null) }
    }

    fun submit(onChanged: () -> Unit) {
        val current = state.value
        if (current.saving) return
        current.rows.firstNotNullOfOrNull { it.validationError() }?.let { error ->
            mutableState.update { it.copy(formError = error) }
            return
        }
        val rows = current.rows.map { it.toRow() }
        if (rows != lastSubmission) { key = newIdempotencyKey(); lastSubmission = rows }
        mutableState.update { it.copy(saving = true, formError = null, bulkResult = null) }
        scope.launch {
            try {
                val result = variants.createVariants(productId, rows, key)
                lastSubmission = null
                mutableState.update { it.copy(saving = false, bulkResult = result, rows = listOf(VariantFormRow())) }
                load(1)
                onChanged()
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                if (e.isDefiniteRejection()) lastSubmission = null
                mutableState.update { it.copy(saving = false, formError = e.serverMessage("Could not add variants.")) }
            }
        }
    }
}
