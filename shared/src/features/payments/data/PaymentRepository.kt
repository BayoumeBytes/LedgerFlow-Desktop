package org.bayoumebytes.ledgerflow.features.payments.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoicePageDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.*

class PaymentRepository(private val client: HttpClient, private val baseUrl: String) {
    private val root = baseUrl.trimEnd('/')
    suspend fun list(query: PaymentListQuery, page: Int): PaymentPageDto {
        require(page in 1..100_000)
        val response = client.get("$root/payments") {
            parameter("page", page); parameter("pageSize", 25); parameter("sort", "-paidAt")
            parameter("from", query.from); parameter("to", query.to)
            if (query.reference.isNotBlank()) parameter("reference", query.reference.trim())
            if (query.method.isNotEmpty()) parameter("paymentMethod", query.method)
            if (query.status.isNotEmpty()) parameter("status", query.status)
        }
        response.requireApiSuccess("Could not load payments: HTTP ${response.status.value}")
        return response.body<PaymentPageDto>()
    }
    suspend fun invoicePayments(invoiceId: String, page: Int): PaymentPageDto {
        require(page in 1..100_000)
        val response = client.get("$root/invoices/${invoiceId.encodeURLPathPart()}/payments") {
            parameter("page", page)
            parameter("pageSize", 10)
            parameter("sort", "-paidAt")
        }
        response.requireApiSuccess("Could not load invoice payments: HTTP ${response.status.value}")
        return response.body<PaymentPageDto>()
    }

    suspend fun recordInvoicePayment(
        invoiceId: String, customerId: String, request: RecordInvoicePaymentRequest, key: String,
    ): RecordInvoicePaymentResponse {
        val tender = request.tenders.singleOrNull()
        if (tender != null) {
            val receipt = create(tender.forInvoice(customerId, invoiceId), key)
            return RecordInvoicePaymentResponse(listOf(receipt))
        }
        val response = client.post("$root/invoices/${invoiceId.encodeURLPathPart()}/payments") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", key)
            setBody(request)
        }
        response.requireApiSuccess("Could not record invoice payment: HTTP ${response.status.value}")
        return response.body<RecordInvoicePaymentResponse>()
    }

    suspend fun detail(id: String): PaymentDetailDto {
        val response = client.get("$root/payments/$id")
        response.requireApiSuccess("Could not load payment: HTTP ${response.status.value}")
        return response.body<PaymentDetailDto>()
    }
    suspend fun create(body: CreatePaymentRequest, key: String): PaymentDetailDto {
        val response = client.post("$root/payments") { contentType(ContentType.Application.Json); header("Idempotency-Key", key); setBody(body) }
        response.requireApiSuccess("Could not record payment: HTTP ${response.status.value}")
        return response.body<PaymentDetailDto>()
    }
    suspend fun allocate(id: String, body: AllocatePaymentRequest, key: String): PaymentDetailDto {
        val response = client.post("$root/payments/$id/allocations") { contentType(ContentType.Application.Json); header("Idempotency-Key", key); setBody(body) }
        response.requireApiSuccess("Could not allocate payment: HTTP ${response.status.value}")
        return response.body<PaymentDetailDto>()
    }
    suspend fun reverse(payment: PaymentDetailDto, allocationId: String?, reason: String, reasonCode: String, key: String) {
        val path = if (allocationId == null) "$root/payments/${payment.id}/reverse" else "$root/payments/${payment.id}/allocations/$allocationId/reverse"
        val response = client.post(path) {
            contentType(ContentType.Application.Json); header("Idempotency-Key", key)
            if (allocationId == null) setBody(ReversePaymentRequest(payment.version, reason, reasonCode))
            else setBody(ReverseAllocationRequest(payment.version, reason))
        }
        response.requireApiSuccess("Could not reverse payment: HTTP ${response.status.value}")
    }
    suspend fun corrections(id: String, page: Int = 1): PaymentCorrectionPageDto {
        val response = client.get("$root/payments/$id/corrections") { parameter("page", page); parameter("pageSize", 25) }
        response.requireApiSuccess("Could not load payment corrections: HTTP ${response.status.value}")
        return response.body<PaymentCorrectionPageDto>()
    }
    suspend fun eligibleInvoices(customerId: String): List<InvoiceListItemDto> {
        val records = mutableListOf<InvoiceListItemDto>()
        var page = 1
        while (true) {
            val response = client.get("$root/customers/$customerId/invoices") {
                parameter("page", page); parameter("pageSize", 100); parameter("status", "ISSUED")
            }
            response.requireApiSuccess("Could not load customer invoices: HTTP ${response.status.value}")
            val result = response.body<InvoicePageDto>()
            records += result.data.filter { it.paymentStatus in listOf("UNPAID", "PARTIALLY_PAID") }
            if (!result.pagination.hasNextPage) break
            check(page < 100_000 && page < result.pagination.totalPages)
            page++
        }
        return records.distinctBy { it.id }
    }
}
