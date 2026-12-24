package org.bayoumebytes.ledgerflow.features.payments.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoicePageDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.*
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits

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
        invoiceId: String, customerId: String, request: RecordInvoicePaymentRequest, key: String, maxAllocation: String? = null,
    ): RecordInvoicePaymentResponse {
        val tender = request.tenders.singleOrNull()
        // The receipt route needs the allocation up front, so it only serves a tender in the invoice's currency.
        // The invoice route converts and handles any excess itself.
        if (tender != null && maxAllocation != null) {
            val receipt = create(tender.forInvoice(customerId, invoiceId, maxAllocation), key)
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

    suspend fun allocateAvailableCreditsToInvoice(
        customerId: String,
        invoiceId: String,
        currency: String,
        amountDue: String,
        idempotencyKey: (paymentId: String) -> String,
    ) {
        require(customerId.isNotBlank() && invoiceId.isNotBlank())
        var dueUnits = paymentUnits(amountDue, currency, enforceReceiptMaximum = false)
            ?: error("Could not read the invoice balance due.")
        if (dueUnits <= 0) return

        val credits = mutableListOf<PaymentListItemDto>()
        var page = 1
        while (true) {
            val response = client.get("$root/payments") {
                parameter("page", page)
                parameter("pageSize", 100)
                parameter("customerId", customerId)
                parameter("currency", currency)
                parameter("status", "POSTED")
            }
            response.requireApiSuccess("Could not load available customer credits: HTTP ${response.status.value}")
            val result = response.body<PaymentPageDto>()
            credits += result.data
            if (!result.pagination.hasNextPage) break
            check(page < 100_000 && page < result.pagination.totalPages)
            page++
        }

        for (credit in credits) {
            if (dueUnits <= 0) break
            if (credit.status != "POSTED" || credit.currency != currency) continue
            val summarizedUnits = paymentUnits(credit.unallocatedAmount, currency, enforceReceiptMaximum = false)
                ?: error("Could not read the available amount for payment: ${credit.id}")
            if (summarizedUnits <= 0) continue
            val payment = detail(credit.id)
            if (payment.status != "POSTED" || payment.currency != currency) continue
            val availableUnits = paymentUnits(payment.unallocatedAmount, currency, enforceReceiptMaximum = false)
                ?: error("Could not read the available amount for payment: ${payment.id}")
            if (availableUnits <= 0) continue
            val appliedUnits = minOf(availableUnits, dueUnits)
            allocate(
                payment.id,
                AllocatePaymentRequest(
                    version = payment.version,
                    allocations = listOf(PaymentAllocationInput(invoiceId, amountFromUnits(appliedUnits, currency))),
                ),
                idempotencyKey(payment.id),
            )
            dueUnits -= appliedUnits
        }
    }

    suspend fun reverse(payment: PaymentDetailDto, allocationId: String?, reason: String, reasonCode: String, key: String): ReversalResponseDto? {
        val path = if (allocationId == null) "$root/payments/${payment.id}/reverse" else "$root/payments/${payment.id}/allocations/$allocationId/reverse"
        val response = client.post(path) {
            contentType(ContentType.Application.Json); header("Idempotency-Key", key)
            if (allocationId == null) setBody(ReversePaymentRequest(payment.version, reason, reasonCode))
            else setBody(ReverseAllocationRequest(payment.version, reason))
        }
        response.requireApiSuccess("Could not reverse payment: HTTP ${response.status.value}")
        // The reversal already succeeded; an unreadable body only costs the opening-balance note.
        return try { response.body<ReversalResponseDto>() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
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

    private fun amountFromUnits(units: Long, currency: String): String =
        if (currency == "LBP") units.toString()
        else "${units / 100}.${(units % 100).toString().padStart(2, '0')}"
}
