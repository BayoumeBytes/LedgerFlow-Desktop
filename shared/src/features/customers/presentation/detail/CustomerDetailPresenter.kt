package org.example.ktckmp.features.customers.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.ktckmp.features.customers.data.CustomerRepository

/** Fetch a fresh profile on opening; cancel requests when switching or closing the dialog. */
class CustomerDetailPresenter(private val repository: CustomerRepository, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(CustomerDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun load(id: String) {
        request?.cancel()
        mutableState.value = CustomerDetailState()
        request = scope.launch {
            try {
                mutableState.value = CustomerDetailState(loading = false, customer = repository.getCustomerById(id))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = CustomerDetailState(loading = false, error = "Could not load customer details.")
            }
        }
    }

    fun cancel() { request?.cancel() }
}
