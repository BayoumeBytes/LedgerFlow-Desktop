package org.bayoumebytes.ledgerflow.features.invoices.data.dto

import kotlinx.serialization.Serializable

/** Invoice summary from GET /invoices. Amounts are decimal strings in [currency]. */
@Serializable
data class InvoiceListItemDto(
    val id: String,
    val total: String,
    val status: String,
    val dueDate: String,
    val credited: String,
    val currency: String,
    val netTotal: String,
    val amountDue: String,
    val isOverdue: Boolean,
    val issueDate: String?,
    val hasReturns: Boolean,
    val customerName: String,
    val invoiceNumber: String?,
    val paymentStatus: String,
    val creditNoteCount: Int,
)
