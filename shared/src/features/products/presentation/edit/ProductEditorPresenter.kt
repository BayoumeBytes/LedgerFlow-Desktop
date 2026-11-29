package org.bayoumebytes.ledgerflow.features.products.presentation.edit

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto

class ProductEditorPresenter(private val repository: ProductRepository, private val original: ProductListItemDto?, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(original?.toEditorState() ?: newProductEditorState())
    val state = mutableState.asStateFlow()
    private var completed = false
    private var key = newIdempotencyKey()
    fun update(form: ProductEditorState) { if (!mutableState.value.saving && !mutableState.value.locked && !completed) mutableState.value = form.copy(error = null) }
    fun save(onSaved: (ProductListItemDto) -> Unit) {
        val form = mutableState.value
        if (form.saving || completed) return
        val error = form.validationError()
        if (error != null) { mutableState.value = form.copy(error = error); return }
        mutableState.value = form.copy(saving = true, locked = original == null, error = null)
        scope.launch {
            try {
                val updated = if (original == null) repository.createProduct(form.toRequest(), key) else repository.updateProduct(original.id, form.toRequest())
                completed = true
                mutableState.value = mutableState.value.copy(saving = false)
                onSaved(updated)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val known = e is ApiHttpException && e.statusCode in 400..499
                if (known) key = newIdempotencyKey()
                mutableState.value = mutableState.value.copy(saving = false, locked = original == null && !known, error = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not save product.") }
        }
    }
}
