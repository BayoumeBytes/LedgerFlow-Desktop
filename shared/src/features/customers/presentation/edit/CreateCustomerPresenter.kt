package org.bayoumebytes.ledgerflow.features.customers.presentation.edit

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository

/** Form-scoped state; cancelled or failed requests leave server records unchanged. */
class CreateCustomerPresenter(private val repository: CustomerRepository, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(CreateCustomerState())
    val state = mutableState.asStateFlow()
    private var completed = false

    fun update(form: CreateCustomerState) {
        if (!mutableState.value.saving && !completed) mutableState.value = form.copy(error = null)
    }

    fun save(onSaved: () -> Unit) {
        val form = mutableState.value
        if (form.saving || completed) return
        val error = form.validationError()
        if (error != null) {
            mutableState.value = form.copy(error = error)
            return
        }
        mutableState.value = form.copy(saving = true, error = null)
        scope.launch {
            try {
                repository.createCustomer(form.toRequest())
                completed = true
                mutableState.value = mutableState.value.copy(saving = false)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not save customer.",
                )
            }
        }
    }
}
