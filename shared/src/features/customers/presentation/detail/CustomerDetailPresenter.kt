package org.bayoumebytes.ledgerflow.features.customers.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

/** Independent requests keep the profile available if ledger or activity reads fail. */
class CustomerDetailPresenter(private val repository: CustomerRepository, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(CustomerDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var invoiceRequest: Job? = null
    private var showVoided = false

    fun load(id: String) {
        request?.cancel()
        mutableState.value = CustomerDetailState(showVoided = showVoided)
        loadInvoices(id)
        request = scope.launch {
            launch {
                val result = fetch("Could not load customer details.") { repository.getCustomerById(id) }
                mutableState.update { it.copy(profile = result) }
            }
            launch {
                val result = fetch("Could not load customer balance.") { repository.getBalance(id) }
                mutableState.update { it.copy(balance = result) }
            }
            launch {
                val result = fetch("Could not load customer payments.") { repository.getPayments(id) }
                mutableState.update { it.copy(payments = result) }
            }
        }
    }

    fun setShowVoided(id: String, value: Boolean) {
        if (value == showVoided) return
        showVoided = value
        mutableState.update { it.copy(showVoided = value, invoices = CustomerDetailSection()) }
        loadInvoices(id)
    }

    private fun loadInvoices(id: String) {
        invoiceRequest?.cancel()
        val includeVoided = showVoided
        invoiceRequest = scope.launch {
            val result = fetch("Could not load customer invoices.") { repository.getInvoices(id, includeVoided) }
            mutableState.update { it.copy(invoices = result) }
        }
    }

    private suspend fun <T> fetch(message: String, block: suspend () -> T): CustomerDetailSection<T> = try {
        CustomerDetailSection(loading = false, data = block())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        CustomerDetailSection(loading = false, error = message)
    }

    fun acceptUpdatedProfile(customer: CustomerDto) {
        mutableState.update { it.copy(profile = CustomerDetailSection(loading = false, data = customer)) }
    }

    /** Archives or restores the loaded customer; [onDone] receives true after an archive and false after a restore. */
    fun setArchived(id: String, archive: Boolean, onDone: (Boolean) -> Unit) {
        if (mutableState.value.archiveBusy) return
        mutableState.update { it.copy(archiveBusy = true, archiveError = null) }
        scope.launch {
            try {
                val customer = if (archive) repository.archiveCustomer(id) else repository.restoreCustomer(id)
                mutableState.update { it.copy(archiveBusy = false, profile = CustomerDetailSection(loading = false, data = customer)) }
                onDone(archive)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = if (archive) "Could not archive customer." else "Could not restore customer."
                mutableState.update { it.copy(archiveBusy = false, archiveError = e.serverMessage(message)) }
            }
        }
    }

    fun cancel() { request?.cancel(); invoiceRequest?.cancel() }
}
