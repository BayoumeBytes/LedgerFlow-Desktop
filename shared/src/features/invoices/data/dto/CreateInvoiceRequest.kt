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
    val variantId: String? = null,
    val colorCode: String? = null,
    val colorName: String? = null,
    val hex: String? = null,
) {
    init {
        require(variantId == null || colorCode == null) { "Send variantId or colorCode, not both." }
        require(colorCode != null || (colorName == null && hex == null)) { "colorName and hex require colorCode." }
    }
}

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
