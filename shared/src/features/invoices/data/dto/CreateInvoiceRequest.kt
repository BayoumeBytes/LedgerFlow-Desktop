package org.bayoumebytes.ledgerflow.features.invoices.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateInvoiceRequest(
    val customerId: String,
    val currency: String,
    val issueDate: String? = null,
    val dueDate: String,
    val notes: String? = null,
    val items: List<CreateInvoiceItem>,
)

@Serializable
data class CreateInvoiceItem(
    val productId: String? = null,
    val quantity: String,
    val discountPercent: String? = null,
    val taxPercent: String? = null,
    val description: String? = null,
    val unit: String? = null,
    val unitPrice: String? = null,
    val fixedDiscountAmount: String? = null,
)

@Serializable
data class InvoiceMutationReceipt(
    val id: String,
    val version: Int,
    val status: String,
    val invoiceNumber: String? = null,
)

@Serializable
internal data class IssueInvoiceRequest(val version: Int)

/** Server draft PATCH intentionally has no notes field. */
@Serializable
data class UpdateInvoiceDraftRequest(
    val version: Int,
    val customerId: String? = null, val currency: String? = null,
    val issueDate: String? = null, val dueDate: String? = null,
    val items: List<CreateInvoiceItem>? = null,
)
