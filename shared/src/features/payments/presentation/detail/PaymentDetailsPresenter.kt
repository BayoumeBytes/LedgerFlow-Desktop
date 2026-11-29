package org.bayoumebytes.ledgerflow.features.payments.presentation.detail

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository

class PaymentDetailsPresenter(private val payments: PaymentRepository, private val customers: CustomerRepository, private val id: String, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(PaymentDetailsState())
    val state = mutableState.asStateFlow()
    private var job: Job? = null
    private var historyJob: Job? = null
    fun load() {
        job?.cancel(); historyJob?.cancel(); mutableState.value = PaymentDetailsState()
        job = scope.launch {
            try {
                val receipt = payments.detail(id)
                ensureActive(); mutableState.update { it.copy(loading = false, payment = receipt) }
                history(1)
                launch { try { val profile = customers.getCustomerById(receipt.customerId); ensureActive(); mutableState.update { it.copy(customer = profile) } } catch (e: CancellationException) { throw e } catch (_: Exception) { } }
                launch { try { val balance = customers.getBalance(receipt.customerId); ensureActive(); mutableState.update { it.copy(balance = balance) } } catch (e: CancellationException) { throw e } catch (_: Exception) { } }
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.update { it.copy(loading = false, error = "Could not load payment.") } }
        }
    }
    fun history(page: Int) {
        if (page !in 1..100_000) return
        historyJob?.cancel(); mutableState.update { it.copy(historyLoading = true, historyError = null, historyPage = page) }
        historyJob = scope.launch {
            try { val rows = payments.corrections(id, page); ensureActive(); mutableState.update { it.copy(historyLoading = false, history = rows) } }
            catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.update { it.copy(historyLoading = false, historyError = "Could not load payment corrections.") } }
        }
    }
    fun cancel() { job?.cancel(); historyJob?.cancel() }
}
