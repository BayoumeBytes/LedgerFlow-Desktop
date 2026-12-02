package org.bayoumebytes.ledgerflow.features.expenses.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.features.expenses.data.ExpenseRepository
import org.bayoumebytes.ledgerflow.features.expenses.data.dto.CreateExpenseRequest
import kotlin.time.Clock

class ExpensesViewModel(private val expenses: ExpenseRepository) : ViewModel() {
    private val today = Clock.System.now().toString().substringBefore('T')
    private fun initial() = ExpensesListState(today.take(4) + "-01-01", today)
    private val mutableState = MutableStateFlow(initial())
    val state = mutableState.asStateFlow()
    private var listJob: Job? = null
    private var initialized = false

    fun ensureLoaded() { if (!initialized) load(1) }
    fun applyFilters(from: String, to: String, method: String, category: String) {
        if (!validDateRange(from, to)) return
        if (state.value.from == from && state.value.to == to &&
            state.value.method == method && state.value.category == category) return
        mutableState.update { it.copy(from = from, to = to, method = method, category = category) }
        load(1)
    }
    fun previous() { if (!state.value.loading && state.value.page > 1) load(state.value.page - 1) }
    fun next() {
        val current = state.value
        if (!current.loading && current.result?.pagination?.hasNextPage == true && current.page < 100_000) load(current.page + 1)
    }
    fun refresh() { if (listJob?.isActive != true) load(state.value.page, keepRows = true) }
    fun retry() { load(state.value.page) }

    fun create(request: CreateExpenseRequest, idempotencyKey: String, onSaved: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                expenses.create(request, idempotencyKey)
                onSaved()
                load(1)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onError("Could not save expense. Check your connection and try again.")
            }
        }
    }

    private fun load(page: Int, keepRows: Boolean = false) {
        initialized = true
        listJob?.cancel()
        val query = state.value
        mutableState.update {
            it.copy(page = page, loading = true, result = it.result.takeIf { keepRows }, error = null)
        }
        listJob = viewModelScope.launch {
            try {
                val result = expenses.list(query.from, query.to, page, query.method, query.category)
                ensureActive()
                mutableState.update { it.copy(loading = false, result = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                mutableState.update { it.copy(loading = false, error = "Could not load expenses.") }
            }
        }
    }

    fun clear() {
        listJob?.cancel()
        initialized = false
        mutableState.value = initial()
    }
}
