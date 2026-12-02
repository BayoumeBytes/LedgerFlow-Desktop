package org.bayoumebytes.ledgerflow.features.corrections.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.corrections.data.dto.*
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentPageDto

/** Shared cookie client is supplied by the application. No independent session or local ledger. */
class CorrectionRepository(private val client: HttpClient, baseUrl: String) {
    private val root = baseUrl.trimEnd('/')
    suspend fun list(refunds: Boolean, page: Int, status: String = "", returnsOnly: Boolean = false, from: String = "", to: String = ""): CorrectionPageDto {
        require(page in 1..100_000)
        val response = client.get("$root/${if (refunds) "refunds" else "credit-notes"}") {
            parameter("page", page); parameter("pageSize", 25); parameter("sort", "-postedAt")
            if (status.isNotBlank()) parameter("status", status)
            if (!refunds && returnsOnly) parameter("hasReturn", "true")
            if (from.isNotBlank()) parameter("from", from)
            if (to.isNotBlank()) parameter("to", to)
        }
        response.requireApiSuccess("Could not load corrections: HTTP ${response.status.value}")
        return response.body()
    }
    suspend fun creditNote(id: String): CreditNoteDetailDto {
        val response = client.get("$root/credit-notes/$id")
        response.requireApiSuccess("Could not load credit note: HTTP ${response.status.value}")
        return response.body()
    }
    suspend fun invoiceCreditNotes(invoiceId: String, page: Int = 1, pageSize: Int = 25, status: String? = null): CorrectionPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get("$root/invoices/$invoiceId/credit-notes") {
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("sort", "-postedAt")
            status?.takeIf { it.isNotBlank() }?.let { parameter("status", it) }
        }
        response.requireApiSuccess("Could not load invoice credit notes: HTTP ${response.status.value}")
        return response.body()
    }
    suspend fun create(body: CreateCreditNoteRequest, key: String): CreditNoteDetailDto {
        val response = client.post("$root/credit-notes") {
            contentType(ContentType.Application.Json); header("Idempotency-Key", key); setBody(body)
        }
        response.requireApiSuccess("Could not create credit note: HTTP ${response.status.value}")
        return response.body()
    }
    suspend fun update(id: String, body: UpdateCreditNoteRequest): CreditNoteDetailDto {
        val response = client.patch("$root/credit-notes/$id") { contentType(ContentType.Application.Json); setBody(body) }
        response.requireApiSuccess("Could not update credit note: HTTP ${response.status.value}")
        return response.body()
    }
    suspend fun deleteDraft(id: String, version: Int) {
        val response = client.delete("$root/credit-notes/$id") { parameter("version", version) }
        response.requireApiSuccess("Could not delete credit note: HTTP ${response.status.value}")
    }
    suspend fun issue(id: String, version: Int, key: String) {
        // The API applies a draft's linked stock return inside this issue transaction. Do not
        // follow with /inventory/adjustments, which would split the correction or double-count stock.
        val response = client.post("$root/credit-notes/$id/issue") {
            contentType(ContentType.Application.Json); header("Idempotency-Key", key); setBody(IssueCreditNoteRequest(version))
        }
        response.requireApiSuccess("Could not issue credit note: HTTP ${response.status.value}")
    }
    suspend fun refund(id: String): CorrectionSummaryDto {
        val response = client.get("$root/refunds/$id")
        response.requireApiSuccess("Could not load refund: HTTP ${response.status.value}")
        return response.body()
    }
    suspend fun createRefund(body: CreateRefundRequest, key: String) {
        val response = client.post("$root/refunds") {
            contentType(ContentType.Application.Json); header("Idempotency-Key", key); setBody(body)
        }
        response.requireApiSuccess("Could not record refund: HTTP ${response.status.value}")
    }
    suspend fun customerPayments(customerId: String, page: Int): PaymentPageDto {
        val response = client.get("$root/customers/$customerId/payments") {
            parameter("page", page); parameter("pageSize", 25); parameter("sort", "-paidAt"); parameter("status", "POSTED")
        }
        response.requireApiSuccess("Could not load customer payments: HTTP ${response.status.value}")
        return response.body()
    }
}
