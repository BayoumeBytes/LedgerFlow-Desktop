package org.bayoumebytes.ledgerflow.features.customers.presentation.selection

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.customerValue

/** Shared searchable, paginated customer selection for forms and statements. */
class CustomerPicker(
    private val repository: CustomerRepository,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(CustomerPickerState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (!initialized) load(1)
    }

    fun search(input: String) {
        if (input == mutableState.value.input && mutableState.value.selected == null) return
        request?.cancel()
        mutableState.value = CustomerPickerState(input = input, search = input.trim())
        load(1, debounce = true)
    }

    fun select(customer: CustomerDto) {
        mutableState.value = mutableState.value.copy(
            selected = customer, input = customer.name.customerValue(), archivedConflict = false, restoreError = null,
        )
    }

    /** Selects a customer known only by id, then loads the profile so its name and archived status are known. */
    fun selectById(id: String) {
        select(CustomerDto(id, name = id))
        scope.launch {
            try {
                val customer = repository.getCustomerById(id)
                if (mutableState.value.selected?.id == id) select(customer)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep the id-only selection; the server still refuses a write for an archived customer.
            }
        }
    }

    /** A write came back 409 "customer is archived": block further submits until the customer is restored. */
    fun markArchivedConflict() {
        mutableState.value = mutableState.value.copy(archivedConflict = true, restoreError = null)
    }

    fun restoreSelected(onRestored: (CustomerDto) -> Unit = {}) {
        val current = mutableState.value
        val id = current.selected?.id ?: return
        if (current.restoring) return
        mutableState.value = current.copy(restoring = true, restoreError = null)
        scope.launch {
            try {
                val restored = repository.restoreCustomer(id)
                if (mutableState.value.selected?.id == id) select(restored)
                mutableState.value = mutableState.value.copy(restoring = false)
                onRestored(restored)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(restoring = false, restoreError = e.serverMessage("Could not restore customer."))
            }
        }
    }

    fun loadMore() {
        val current = mutableState.value
        val pagination = current.pagination ?: return
        if (current.loading || !pagination.hasNextPage || pagination.page >= 100_000) return
        load(pagination.page + 1)
    }

    fun retry() {
        if (mutableState.value.loading) return
        val current = mutableState.value
        load(if (current.pagination?.hasNextPage == true) current.pagination.page + 1 else 1)
    }

    fun clear() {
        request?.cancel()
        request = null
        initialized = false
        mutableState.value = CustomerPickerState()
    }

    private fun load(page: Int, debounce: Boolean = false) {
        request?.cancel()
        initialized = true
        val query = mutableState.value.search
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        request = scope.launch {
            try {
                if (debounce) delay(300)
                val response = repository.getCustomers(page = page, pageSize = 25, search = query)
                val previous = if (page == 1) emptyList() else mutableState.value.customers
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    customers = (previous + response.data).distinctBy { it.id },
                    pagination = response.pagination,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = "Could not load customers.")
            }
        }
    }
}
