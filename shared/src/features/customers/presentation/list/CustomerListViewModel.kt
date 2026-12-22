package org.bayoumebytes.ledgerflow.features.customers.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerArchiveEvents
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

/**
 * One instance per list. The archived list is its own instance, so the active and archived rows and pages never mix.
 */
class CustomerListViewModel(
    private val repository: CustomerRepository,
    private val archived: Boolean = false,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CustomerListState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var initialized = false

    init {
        // Any archive or restore, from any screen, invalidates both lists.
        viewModelScope.launch { CustomerArchiveEvents.events.collect { invalidate() } }
    }

    /** Refetch the visible page if this list has ever been shown; otherwise it loads fresh when first opened. */
    fun invalidate() {
        if (initialized) load(mutableState.value.requestedPage, keepRows = true)
    }

    fun archive(customer: CustomerDto, onSuccess: () -> Unit) =
        change(customer.id, "Could not archive customer.", onSuccess) { repository.archiveCustomer(it) }

    fun restore(customer: CustomerDto, onSuccess: () -> Unit) =
        change(customer.id, "Could not restore customer.", onSuccess) { repository.restoreCustomer(it) }

    private fun change(id: String, failure: String, onSuccess: () -> Unit, call: suspend (String) -> CustomerDto) {
        val current = mutableState.value
        if (id in current.busyIds) return
        mutableState.value = current.copy(busyIds = current.busyIds + id, actionError = null)
        viewModelScope.launch {
            try {
                call(id)
                mutableState.update { latest ->
                    val removed = latest.customers.any { it.id == id }
                    latest.copy(
                        customers = latest.customers.filterNot { it.id == id },
                        pagination = latest.pagination?.takeIf { removed }?.let { it.copy(total = (it.total - 1).coerceAtLeast(0)) } ?: latest.pagination,
                        busyIds = latest.busyIds - id,
                    )
                }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update { it.copy(busyIds = it.busyIds - id, actionError = e.serverMessage(failure)) }
            }
        }
    }

    fun ensureLoaded() {
        if (!initialized) load(1)
    }

    /** Searches all customers on the server, restarting from page 1. */
    fun setSearch(search: String) {
        if (search == mutableState.value.search) return
        mutableState.value = mutableState.value.copy(search = search)
        load(1, debounce = true)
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

    private fun load(page: Int, debounce: Boolean = false, keepRows: Boolean = false) {
        request?.cancel()
        initialized = true
        val current = mutableState.value
        mutableState.value = if (keepRows) current.copy(loading = true, error = null)
            else CustomerListState(requestedPage = page, search = current.search, busyIds = current.busyIds, actionError = current.actionError)
        request = viewModelScope.launch {
            try {
                if (debounce) delay(300)
                val response = repository.getCustomers(page = page, pageSize = 20, search = current.search, archived = archived)
                if (response.data.isEmpty() && page > 1) {
                    // The last row of a page was archived or restored: step back to the previous page.
                    load(page - 1)
                    return@launch
                }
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
