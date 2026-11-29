package org.bayoumebytes.ledgerflow.features.corrections.presentation.refund

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.data.dto.CorrectionSummaryDto
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.correctionMessage

data class RefundDetailState(val refund: CorrectionSummaryDto? = null, val loading: Boolean = true, val error: String? = null)

class RefundDetailPresenter(private val repository: CorrectionRepository, private val id: String, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(RefundDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    fun load() {
        request?.cancel()
        mutableState.value = RefundDetailState()
        request = scope.launch {
            try {
                mutableState.value = RefundDetailState(refund = repository.refund(id), loading = false)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = RefundDetailState(loading = false, error = e.correctionMessage())
            }
        }
    }
    fun cancel() { request?.cancel() }
}
