package org.example.ktckmp.features.invoices.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// VERIFY legacy /invoice response. v1 /invoices uses { data, pagination } instead.
@Serializable
data class InvoiceListItemDto(
    val id: String,
    val invoiceNumber: String,
    val product: InvoiceProductDto,
    val description: String,
    val quantity: Int,
    val unit: Int,
    val currency: String,
    val usdToLbpRate: String,
    val unitPrice: InvoiceMoneyDto,
    val subTotal: InvoiceMoneyDto,
    val discountPercent: Int,
    val discountAmount: InvoiceMoneyDto,
    val taxPercent: Int,
    val taxAmount: InvoiceMoneyDto,
    val invoiceTotal: InvoiceMoneyDto,
    val amountPaid: InvoiceMoneyDto,
    val lineTotal: InvoiceMoneyDto,
    val previousBalanceAtIssue: InvoiceMoneyDto,
    val customerBalanceDue: InvoiceMoneyDto,
    val position: Int,
    val issued: String,
    val status: ApiInvoiceStatus,
    val paymentStatus: String,
    val dueDate: String,
    val isOverdue: Boolean,
    val client: InvoiceClientDto,
    val company: CompanyDto,
    val issueDate: String,
)

@Serializable
data class InvoiceProductDto(
    val id: String,
)

@Serializable
data class InvoiceMoneyDto(
    @SerialName("USD") val usd: String,
    @SerialName("LBP") val lbp: String,
)

@Serializable
data class CompanyDto(
    val companyname: String,
    val address: String?,
    val phone: String,
    val email: String?,
    val logo: String?,
    val invoiceFooter: String?,
)

@Serializable
data class InvoiceClientDto(
    val id: String,
    @SerialName("FullName") val fullName: String,
    val phone: String,
)

@Serializable
enum class ApiInvoiceStatus {
    @SerialName("DRAFT")
    Draft,

    @SerialName("ISSUED")
    Issued,

    @SerialName("VOID")
    Void,
}
