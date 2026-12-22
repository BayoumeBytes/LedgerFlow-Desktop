package org.bayoumebytes.ledgerflow.features.invoices.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** GET /invoices/{id}. Money and quantities retain the server's exact decimal strings. */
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
    val customer: InvoiceCustomerDto? = null,
    val company: InvoiceCompanyDto? = null,
    val customerAccount: InvoiceCustomerAccountDto? = null,
    val convertedTotals: JsonObject? = null,
    val corrections: InvoiceCorrectionsDto? = null,
    val description: String? = null,
    val notes: String? = null,
    val financialSnapshot: JsonObject? = null,
    val snapshotSource: String? = null,
    val isOverdue: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    /** Server must compute this from historical stock deductions, settlements and corrections. */
    val canVoid: Boolean? = null,
    /** The voided invoice this one corrects. */
    val revisionOf: InvoiceRefDto? = null,
    /** The revision that replaced this voided invoice. */
    val replacedBy: InvoiceRefDto? = null,
)

@Serializable
data class InvoiceRefDto(val id: String, val invoiceNumber: String? = null)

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
    val position: Int? = null,
    val amount: String? = null,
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
    val variantId: String? = null,
    val colorCode: String? = null,
    val colorName: String? = null,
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

@Serializable
data class InvoiceCustomerDto(
    val id: String? = null,
    val name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val address: String? = null,
)

@Serializable
data class InvoiceCompanyDto(
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val logoUrl: String? = null,
    val invoiceFooter: String? = null,
)

@Serializable
data class InvoiceCorrectionsDto(
    val creditNoteCount: Int = 0,
    val hasReturns: Boolean = false,
)

/** Account amounts use accountingCurrency, which may differ from the invoice currency. */
@Serializable
data class InvoiceCustomerAccountDto(
    val accountingCurrency: String? = null,
    val previousBalanceAtIssue: String? = null,
    val balanceAfterIssue: String? = null,
    val currentBalance: String? = null,
)
