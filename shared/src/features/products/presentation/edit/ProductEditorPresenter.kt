package org.example.ktckmp.features.products.presentation.edit

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.ktckmp.core.network.ApiHttpException
import org.example.ktckmp.features.products.data.ProductRepository
import org.example.ktckmp.features.products.data.dto.ProductListItemDto

class ProductEditorPresenter(private val repository: ProductRepository, private val original: ProductListItemDto?, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(original?.toEditorState() ?: newProductEditorState())
    val state = mutableState.asStateFlow()
    private var completed = false
    fun update(form: ProductEditorState) { if (!mutableState.value.saving && !completed) mutableState.value = form.copy(error = null) }
    fun save(onSaved: (ProductListItemDto) -> Unit) {
        val form = mutableState.value
        if (form.saving || completed) return
        val error = form.validationError()
        if (error != null) { mutableState.value = form.copy(error = error); return }
        mutableState.value = form.copy(saving = true, error = null)
        scope.launch {
            try {
                val updated = if (original == null) repository.createProduct(form.toRequest()) else repository.updateProduct(original.id, form.toRequest())
                completed = true
                mutableState.value = mutableState.value.copy(saving = false)
                onSaved(updated)
            } catch (e: CancellationException) { throw e } catch (e: Exception) { mutableState.value = mutableState.value.copy(saving = false, error = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not save product.") }
        }
    }
}
