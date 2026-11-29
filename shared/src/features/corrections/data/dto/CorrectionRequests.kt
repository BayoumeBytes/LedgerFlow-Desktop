package org.bayoumebytes.ledgerflow.features.corrections.data.dto

import kotlinx.serialization.Serializable

/** Quantities and money remain exact decimal strings. The server calculates credit amounts. */
@Serializable
data class CreditNoteItemRequest(val invoiceItemId: String, val quantity: String)

@Serializable
data class CreateCreditNoteRequest(
    val invoiceId: String, val reasonCode: String, val reason: String,
    val items: List<CreditNoteItemRequest>, val restock: Boolean,
)

@Serializable
data class UpdateCreditNoteRequest(
    val invoiceId: String, val reasonCode: String, val reason: String,
    val items: List<CreditNoteItemRequest>, val restock: Boolean, val version: Int,
)

@Serializable
data class IssueCreditNoteRequest(val version: Int)

@Serializable
data class CreateRefundRequest(
    val paymentId: String, val customerId: String, val currency: String,
    val amount: String, val paymentMethod: String, val reason: String,
    val reference: String? = null, val reasonCode: String,
)
