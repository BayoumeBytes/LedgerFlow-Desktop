package org.bayoumebytes.ledgerflow.features.corrections.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

/** Credit-note and refund lists share the correction controller's paginated response. */
@Serializable
data class CorrectionPageDto(val data: List<CorrectionSummaryDto>, val pagination: PaginationDto)

@Serializable
data class CorrectionSummaryDto(
    val id: String, val customerId: String, val currency: String, val status: String,
    val version: Int, val kind: String? = null, val reasonCode: String? = null,
    val reason: String? = null, val postedAt: String? = null,
    val amount: String? = null, val invoiceId: String? = null,
    val creditNoteNumber: String? = null, val hasReturn: Boolean = false,
    val paymentId: String? = null, val paymentMethod: String? = null,
    val reference: String? = null, val allocationId: String? = null,
)

@Serializable
data class CreditNoteDetailDto(
    val id: String, val invoiceId: String, val invoiceNumber: String,
    val customerId: String, val currency: String, val status: String,
    val reasonCode: String, val reason: String, val version: Int,
    val restock: Boolean, val items: List<CreditNoteLineDto>,
    val creditNoteNumber: String? = null, val issuedAt: String? = null,
    val totals: CreditNoteTotalsDto? = null,
)

@Serializable
data class CreditNoteLineDto(
    val invoiceItemId: String, val quantity: String,
    val description: String? = null, val unit: String? = null,
    val unitPrice: String? = null, val subtotal: String? = null,
    val discountAmount: String? = null, val taxAmount: String? = null, val total: String? = null,
)

@Serializable
data class CreditNoteTotalsDto(val subtotal: String, val discount: String, val tax: String, val total: String)
