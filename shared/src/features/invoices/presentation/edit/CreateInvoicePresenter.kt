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
import org.bayoumebytes.ledgerflow.features.customers.data.isCustomerArchivedConflict
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.isCatalogPriceConflict
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.CreateInvoiceRequest
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceMutationReceipt
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import kotlin.random.Random

/** Form-scoped state for creating and posting server invoices. */
class CreateInvoicePresenter(
    private val invoices: InvoiceRepository,
    customers: CustomerRepository,
    products: ProductRepository,
    private val payments: PaymentRepository,
    private val scope: CoroutineScope,
    initialCustomer: CustomerDto? = null,
    /** Only OWNER and ADMIN may send manual lines; the server answers 403 to anyone else. */
    private val canCreateItems: Boolean = false,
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
    private var addedLines = 0

    fun update(form: CreateInvoiceState) {
        if (!mutableState.value.locked) mutableState.value = form.copy(error = null)
    }

    fun updateLine(key: String, change: (ServerInvoiceLine) -> ServerInvoiceLine) {
        val current = mutableState.value
        update(current.copy(lines = current.lines.map { if (it.key == key) change(it) else it }))
    }

    fun addProduct(product: ProductListItemDto) {
        val current = mutableState.value
        if (current.locked) return
        val error = when {
            !product.isActive -> "This product is archived."
            product.currency != current.currency -> "Products must use the invoice currency."
            !product.hasVariants && current.lines.any { it.productId == product.id && !it.isColorLine } -> "Product already added. Edit its quantity."
            else -> null
        }
        if (error != null) {
            mutableState.value = current.copy(error = error)
            return
        }
        productPicker.select(product)
        val line = ServerInvoiceLine(product.id, product.name, product.unitPrice, product.currency, hasVariants = product.hasVariants)
        update(current.copy(lines = current.lines + line.copy(key = "${product.id}#${++addedLines}")))
    }

    /** Turns the typed text into a new-item line; the product is created when the invoice is issued. */
    fun addNewItem(description: String) {
        val current = mutableState.value
        val name = description.trim()
        if (current.locked || !canCreateItems || name.isEmpty()) return
        val key = "new#${++addedLines}"
        productPicker.search("")
        update(current.copy(lines = current.lines + ServerInvoiceLine(
            productId = key, name = name, unitPrice = "", currency = current.currency, newItem = true, key = key,
        )))
    }

    /** Back to the catalog search: the manual fields are dropped, so no productId ever meets createProduct. */
    fun switchToCatalog(key: String) {
        val current = mutableState.value
        val line = current.lines.firstOrNull { it.key == key && it.newItem }
        if (current.locked || line == null) return
        productPicker.search(line.name)
        update(current.copy(lines = current.lines.filterNot { it.key == key }))
    }

    /** Another row of the same product with its own color, quantity and price. */
    fun addRow(key: String) {
        val current = mutableState.value
        if (current.locked) return
        val source = current.lines.indexOfFirst { it.key == key }.takeIf { it >= 0 } ?: return
        val base = current.lines[source]
        val row = ServerInvoiceLine(base.productId, base.name, base.unitPrice, base.currency, hasVariants = base.hasVariants)
        val lines = current.lines.toMutableList()
        val last = lines.indexOfLast { it.productId == base.productId }
        lines.add(last + 1, row.copy(key = "${base.productId}#${++addedLines}"))
        update(current.copy(lines = lines))
    }

    fun submit(post: Boolean, onSuccess: (Boolean) -> Unit) {
        val current = mutableState.value
        if (current.saving || completed) return
        val customer = customerPicker.state.value.selected
        if (customerPicker.state.value.selectedArchived) return
        val error = current.validationError(customer != null)
        if (error != null) {
            mutableState.value = current.copy(error = error)
            return
        }
        val body = CreateInvoiceRequest(customer!!.id, current.currency, current.issueDate.trim(), current.dueDate.trim(), current.notes.trim(), current.requestItems())
        mutableState.value = current.copy(saving = true, locked = true, error = null, priceConflict = false)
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
                // The archived-customer notice (with a restore button) replaces the generic failure text.
                val priceConflict = e.isCatalogPriceConflict()
                val archived = e.isCustomerArchivedConflict()
                if (archived) customerPicker.markArchivedConflict()
                mutableState.value = mutableState.value.copy(
                    saving = false, locked = !editable, priceConflict = priceConflict,
                    error = if (archived) null else if (issued) {
                        "Invoice was posted, but customer balance could not be applied: " +
                            ((e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Unknown error.")
                    } else {
                        (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not save invoice."
                    },
                )
            }
        }
    }

    private fun newKey(): String = List(32) { Random.nextInt(16).toString(16) }.joinToString("")
}
