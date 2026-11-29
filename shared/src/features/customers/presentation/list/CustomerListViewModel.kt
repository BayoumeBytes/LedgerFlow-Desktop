package org.bayoumebytes.ledgerflow.features.customers.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository

class CustomerListViewModel(private val repository: CustomerRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(CustomerListState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (!initialized) load(1)
    }

    fun setSearch(search: String) {
        mutableState.value = mutableState.value.copy(search = search)
    }

    fun previousPage() {
        val current = mutableState.value
        if (!current.loading && current.error == null && current.requestedPage > 1)
            load(current.requestedPage - 1)
    }

    fun nextPage() {
        val current = mutableState.value
        if (!current.loading && current.error == null && current.pagination?.hasNextPage == true && current.requestedPage < 100_000)
            load(current.requestedPage + 1)
    }

    fun retry() = load(mutableState.value.requestedPage)

    fun refreshAfterCreate() = load(1)

    fun refreshVisiblePage() {
        if (request?.isActive != true) load(mutableState.value.requestedPage, keepRows = true)
    }

    private fun load(page: Int, keepRows: Boolean = false) {
        request?.cancel()
        initialized = true
        val current = mutableState.value
        mutableState.value = if (keepRows) current.copy(loading = true, error = null)
            else CustomerListState(requestedPage = page, search = current.search)
        request = viewModelScope.launch {
            try {
                val response = repository.getCustomers(page = page, pageSize = 20)
                mutableState.value = mutableState.value.copy(
                    loading = false, customers = response.data, pagination = response.pagination,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = "Could not load customers.")
            }
        }
    }

    fun clear() {
        request?.cancel()
        request = null
        initialized = false
        mutableState.value = CustomerListState()
    }
}
