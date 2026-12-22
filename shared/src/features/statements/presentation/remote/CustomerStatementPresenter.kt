package org.bayoumebytes.ledgerflow.features.statements.presentation.remote

import org.bayoumebytes.ledgerflow.core.model.validDateRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository
import kotlin.time.Clock

class CustomerStatementPresenter(
    private val repository: StatementRepository,
    private var customerId: String?,
    private val scope: CoroutineScope,
) {
    private val today = Clock.System.now().toString().substringBefore('T')
    private val mutableState = MutableStateFlow(CustomerStatementState(today.take(7) + "-01", today, loading = customerId != null, customerId = customerId))
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun applyRange(from: String, to: String) {
        if (!validDateRange(from, to)) {
            mutableState.value = mutableState.value.copy(error = "Enter a valid date range.")
            return
        }
        if (customerId == null) {
            mutableState.value = mutableState.value.copy(from = from, to = to, error = null)
        } else load(from, to, 1, null)
    }

    fun retry() {
        val current = mutableState.value
        load(current.from, current.to, current.page, current.cutoff)
    }

    fun refresh() {
        val current = state.value
        if (!current.loading) load(current.from, current.to, current.page, null)
    }

    fun previousPage() {
        val current = mutableState.value
        if (!current.loading && current.error == null && current.page > 1)
            load(current.from, current.to, current.page - 1, current.cutoff)
    }

    fun nextPage() {
        val current = mutableState.value
        if (!current.loading && current.error == null && current.report?.pagination?.hasNextPage == true && current.page < 100_000)
            load(current.from, current.to, current.page + 1, current.cutoff)
    }

    /** Pages and balances belong to one includeVoided value, so changing it starts again at page 1. */
    fun setIncludeVoided(value: Boolean) {
        val current = mutableState.value
        if (current.includeVoided == value) return
        mutableState.value = current.copy(includeVoided = value, page = 1, cutoff = null)
        if (customerId != null) load(current.from, current.to, 1, null)
    }

    fun selectCustomer(id: String) {
        customerId = id
        val current = mutableState.value
        load(current.from, current.to, 1, null)
    }

    fun clearCustomer() {
        request?.cancel()
        customerId = null
        mutableState.value = mutableState.value.copy(customerId = null, loading = false, report = null, cutoff = null, page = 1, error = null)
    }

    private fun load(from: String, to: String, page: Int, cutoff: String?) {
        val targetId = customerId ?: return
        request?.cancel()
        val includeVoided = mutableState.value.includeVoided
        mutableState.value = CustomerStatementState(from, to, page, cutoff, customerId = targetId, includeVoided = includeVoided)
        request = scope.launch {
            try {
                val report = repository.getStatement(targetId, from, to, page, cutoff, includeVoided)
                ensureActive()
                if (customerId != targetId) return@launch
                mutableState.value = CustomerStatementState(from, to, page, report.cutoff, loading = false, report = report, customerId = targetId, includeVoided = includeVoided)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                mutableState.value = mutableState.value.copy(loading = false, error = "Could not load customer statement.")
            }
        }
    }

    fun cancel() { request?.cancel() }
}
