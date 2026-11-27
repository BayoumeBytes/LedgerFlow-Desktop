package org.example.ktckmp.features.customers.presentation.edit

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.ktckmp.core.network.ApiHttpException
import org.example.ktckmp.core.network.newIdempotencyKey
import org.example.ktckmp.features.customers.data.CustomerRepository

/** Form-scoped state; cancelled or failed forms do not mutate the demo store. */
class CreateCustomerPresenter(private val repository: CustomerRepository, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(CreateCustomerState())
    val state = mutableState.asStateFlow()
    private var completed = false
    private var key = newIdempotencyKey()

    fun update(form: CreateCustomerState) {
        if (!mutableState.value.saving && !mutableState.value.locked && !completed) mutableState.value = form.copy(error = null)
    }

    fun save(onSaved: () -> Unit) {
        val form = mutableState.value
        if (form.saving || completed) return
        val error = form.validationError()
        if (error != null) {
            mutableState.value = form.copy(error = error)
            return
        }
        mutableState.value = form.copy(saving = true, locked = true, error = null)
        scope.launch {
            try {
                repository.createCustomer(form.toRequest(), key)
                completed = true
                mutableState.value = mutableState.value.copy(saving = false)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val known = e is ApiHttpException && e.statusCode in 400..499
                if (known) key = newIdempotencyKey()
                mutableState.value = mutableState.value.copy(
                    saving = false, locked = !known,
                    error = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not save customer.",
                )
            }
        }
    }
}
