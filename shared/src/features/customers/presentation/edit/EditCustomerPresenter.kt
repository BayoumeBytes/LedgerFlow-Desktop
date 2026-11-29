package org.bayoumebytes.ledgerflow.features.customers.presentation.edit

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

/** Initialized entirely from the fetched profile; editing does not trigger GET requests. */
class EditCustomerPresenter(
    private val repository: CustomerRepository,
    private val customer: CustomerDto,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(customer.toEditState())
    val state = mutableState.asStateFlow()
    private var completed = false

    fun update(form: CreateCustomerState) {
        if (!mutableState.value.saving && !completed)
            mutableState.value = form.copy(includeOpeningBalance = false, error = null)
    }

    fun save(onSaved: (CustomerDto) -> Unit) {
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
                val updated = repository.updateCustomer(customer.id, form.toUpdateRequest())
                completed = true
                mutableState.value = mutableState.value.copy(saving = false)
                onSaved(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not update customer.",
                )
            }
        }
    }
}
