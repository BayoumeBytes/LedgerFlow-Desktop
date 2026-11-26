package org.example.ktckmp.features.invoices.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * GET /api/v1/invoices/{invoiceId}, LedgerFlow v1 OpenAPI.
 * Monetary strings are major units in [currency]; never convert them to floating point.
 * Opaque snapshots stay JSON objects because the available OpenAPI does not specify their fields.
 * The current preview still displays the loaded legacy list row, not this endpoint.
 */
@Serializable
data class InvoiceDetailDto(
    val id: String,
    val currency: String,
    val items: List<InvoiceDetailLineDto>,
    val totals: InvoiceTotalsDto,
    val version: Int,
    val invoiceNumber: String? = null,
    val status: String? = null,
    val paymentStatus: String? = null,
    val exchangeRate: JsonObject? = null,
    val dates: InvoiceDatesDto? = null,
    val customer: JsonObject? = null,
    val company: JsonObject? = null,
    val customerAccount: JsonObject? = null,
    val convertedTotals: JsonObject? = null,
    val corrections: JsonObject? = null,
)

@Serializable
data class InvoiceDatesDto(
    val issueDate: String? = null,
    val issuedAt: String? = null,
    val dueDate: String? = null,
)

@Serializable
data class InvoiceDetailLineDto(
    val id: String? = null,
    val productId: String? = null,
    val description: String? = null,
    val unit: String? = null,
    val quantity: String? = null,
    val unitPrice: String? = null,
    val discountPercent: String? = null,
    val fixedDiscountAmount: String? = null,
    val taxPercent: String? = null,
    val subtotal: String? = null,
    val discountAmount: String? = null,
    val taxAmount: String? = null,
    val total: String? = null,
)

@Serializable
data class InvoiceTotalsDto(
    val subtotal: String? = null,
    val discount: String? = null,
    val tax: String? = null,
    val total: String? = null,
    val credited: String? = null,
    val netTotal: String? = null,
    val paid: String? = null,
    val amountDue: String? = null,
)
