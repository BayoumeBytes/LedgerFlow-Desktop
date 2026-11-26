package org.example.ktckmp.features.invoices.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateInvoiceRequest(
    val customerId: String,
    val currency: String,
    val issueDate: String,
    val dueDate: String,
    val notes: String,
    val items: List<CreateInvoiceItem>,
)

@Serializable
data class CreateInvoiceItem(
    val productId: String,
    val quantity: String,
    val discountPercent: String,
    val taxPercent: String,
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
