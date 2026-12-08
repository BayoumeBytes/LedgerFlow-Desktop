package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPicker
import org.bayoumebytes.ledgerflow.features.products.presentation.selection.ProductPicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.CreateInvoiceRequest
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceMutationReceipt
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import kotlin.random.Random
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.bayoumebytes.ledgerflow.core.offline.OfflineServices
import org.bayoumebytes.ledgerflow.core.offline.LocalInvoiceDraft
import kotlin.time.Clock

/** Form-scoped presentation state. Never writes server IDs into the demo store. */
class CreateInvoicePresenter(
    private val invoices: InvoiceRepository,
    customers: CustomerRepository,
    products: ProductRepository,
    private val payments: PaymentRepository,
    private val scope: CoroutineScope,
    initialCustomer: CustomerDto? = null,
) {
    val customerPicker = CustomerPicker(customers, scope).apply { initialCustomer?.let { select(it) } }
    val productPicker = ProductPicker(products, scope)
    private val mutableState = MutableStateFlow(CreateInvoiceState())
    val state = mutableState.asStateFlow()
    private var createKey = newKey()
    private val issueKey = newKey()
    private val allocationKeys = mutableMapOf<String, String>()
    private var completed = false
    private var issued = false
    private var created: InvoiceMutationReceipt? = null

    fun update(form: CreateInvoiceState) {
        if (!mutableState.value.locked) mutableState.value = form.copy(error = null)
    }

    fun updateLine(id: String, change: (ServerInvoiceLine) -> ServerInvoiceLine) {
        val current = mutableState.value
        update(current.copy(lines = current.lines.map { if (it.productId == id) change(it) else it }))
    }

    fun addProduct(product: ProductListItemDto) {
        val current = mutableState.value
        if (current.locked) return
        val error = when {
            !product.isActive -> "This product is archived."
            product.currency != current.currency -> "Products must use the invoice currency."
            current.lines.any { it.productId == product.id } -> "Product already added. Edit its quantity."
            else -> null
        }
        if (error != null) {
            mutableState.value = current.copy(error = error)
            return
        }
        productPicker.select(product)
        update(current.copy(lines = current.lines + ServerInvoiceLine(product.id, product.name, product.unitPrice, product.currency)))
    }

    fun submit(post: Boolean, onSuccess: (Boolean) -> Unit) {
        val current = mutableState.value
        if (current.saving || completed) return
        val customer = customerPicker.state.value.selected
        val error = current.validationError(customer != null)
        if (error != null) {
            mutableState.value = current.copy(error = error)
            return
        }
        val body = CreateInvoiceRequest(customer!!.id, current.currency, current.issueDate.trim(), current.dueDate.trim(), current.notes.trim(), current.lines.map { it.toRequest() })
        mutableState.value = current.copy(saving = true, locked = true, error = null)
        scope.launch {
            try {
                val receipt = created ?: invoices.createInvoice(body, createKey).also { created = it }
                mutableState.value = mutableState.value.copy(draftSaved = true)
                if (post) {
                    if (!issued) {
                        invoices.issueInvoice(receipt, issueKey)
                        issued = true
                        mutableState.value = mutableState.value.copy(posted = true)
                    }
                    val issuedInvoice = invoices.getInvoiceById(receipt.id)
                    val due = checkNotNull(issuedInvoice.totals.amountDue) {
                        "Invoice was posted, but its balance due could not be read."
                    }
                    payments.allocateAvailableCreditsToInvoice(
                        customerId = body.customerId,
                        invoiceId = receipt.id,
                        currency = issuedInvoice.currency,
                        amountDue = due,
                        idempotencyKey = { paymentId -> allocationKeys.getOrPut(paymentId, ::newKey) },
                    )
                }
                mutableState.value = mutableState.value.copy(saving = false)
                completed = true
                onSuccess(post)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A rejected create has no draft. A lost response keeps the same payload/key for retry.
                val editable = created == null && e is ApiHttpException && e.statusCode in 400..499
                if (editable) createKey = newKey()
                mutableState.value = mutableState.value.copy(
                    saving = false, locked = !editable,
                    error = if (issued) {
                        "Invoice was posted, but customer balance could not be applied: " +
                            ((e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Unknown error.")
                    } else {
                        (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not save invoice."
                    },
                )
            }
        }
    }

    fun saveLocally(onSaved: (Boolean) -> Unit) {
        val current = mutableState.value
        if (current.locked || current.saving || completed) return
        val customer = customerPicker.state.value.selected
        val error = current.validationError(customer != null)
        val account = OfflineServices.runtime.state.value.scope
        if (error != null || account == null) {
            mutableState.value = current.copy(error = error ?: "No active company.")
            return
        }
        val body = CreateInvoiceRequest(customer!!.id, current.currency, current.issueDate.trim(), current.dueDate.trim(), current.notes.trim(), current.lines.map { it.toRequest() })
        mutableState.value = current.copy(saving = true)
        scope.launch {
            try {
                val json = Json.parseToJsonElement(Json.encodeToString(body)).jsonObject
                OfflineServices.database.saveDraft(account, LocalInvoiceDraft(createKey, json, Clock.System.now().toString(), createKey))
                completed = true
                onSaved(false)
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                mutableState.value = current.copy(error = "Could not save local draft.")
            } finally { mutableState.value = mutableState.value.copy(saving = false) }
        }
    }

    private fun newKey(): String = List(32) { Random.nextInt(16).toString(16) }.joinToString("")
}
