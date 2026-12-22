package org.bayoumebytes.ledgerflow.features.invoices.data

import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.*
import io.ktor.client.request.patch
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonObject

class InvoiceRepository(private val client: HttpClient, private val baseUrl: String) {

    suspend fun getInvoices(
        page: Int = 1,
        pageSize: Int = 25,
        sort: String = "-issueDate",
        query: InvoiceListQuery = InvoiceListQuery(),
    ): InvoicePageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)

        val response = client.get("${baseUrl.trimEnd('/')}/invoices") {
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("sort", sort)
            mapOf(
                "search" to query.search, "invoiceNumber" to query.invoiceNumber, "status" to query.status,
                "paymentStatus" to query.paymentStatus, "customerName" to query.customerName,
                "issueFrom" to query.issueFrom, "issueTo" to query.issueTo,
            ).forEach { (key, value) -> if (value.isNotBlank()) parameter(key, value.trim()) }
            if (query.overdue) parameter("overdue", true)
            if (query.includeArchived) parameter("includeArchived", true)
            if (query.includeVoided) parameter("includeVoided", "true")
        }

        if (response.status == HttpStatusCode.Unauthorized) {
            error("Your session expired, Please Sign in again")
        }

        response.requireApiSuccess("Could not load invoices: HTTP ${response.status.value}")

        return response.body<InvoicePageDto>()
    }

    suspend fun createInvoice(request: CreateInvoiceRequest, idempotencyKey: String): InvoiceMutationReceipt {
        val response = client.post("${baseUrl.trimEnd('/')}/invoices") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not create invoice: HTTP ${response.status.value}")
        return response.body<InvoiceMutationReceipt>()
    }

    suspend fun issueInvoice(invoice: InvoiceMutationReceipt, idempotencyKey: String) {
        val response = client.post("${baseUrl.trimEnd('/')}/invoices/${invoice.id}/issue") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(IssueInvoiceRequest(invoice.version))
        }
        response.requireApiSuccess("Could not post invoice: HTTP ${response.status.value}")
    }

    suspend fun updateDraft(id: String, request: UpdateInvoiceDraftRequest): InvoiceDetailDto {
        require(request.version > 0)
        require(request.customerId != null || request.currency != null || request.issueDate != null || request.dueDate != null || request.items != null)
        val response = client.patch("${baseUrl.trimEnd('/')}/invoices/$id") {
            contentType(ContentType.Application.Json); setBody(request)
        }
        response.requireApiSuccess("Could not update server draft. Review any version conflict.")
        // PATCH response envelopes can differ from detail; fetch the authoritative detail after success.
        val detail = client.get("${baseUrl.trimEnd('/')}/invoices/$id")
        detail.requireApiSuccess("Draft saved but updated details could not load.")
        return detail.body()
    }
    suspend fun deleteDraft(id: String, version: Int) {
        require(version > 0)
        val response = client.delete("${baseUrl.trimEnd('/')}/invoices/$id") { parameter("version", version) }
        response.requireApiSuccess("Could not delete server draft. Review any version conflict.")
    }

    suspend fun voidInvoice(id: String, request: VoidInvoiceRequest, idempotencyKey: String): VoidInvoiceReceipt {
        val response = client.post("${baseUrl.trimEnd('/')}/invoices/$id/void") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not void invoice: HTTP ${response.status.value}")
        return response.body<VoidInvoiceReceipt>()
    }

    /** Voids the invoice and issues a corrected copy; the receipt carries the new invoice id. */
    suspend fun reviseInvoice(id: String, body: JsonObject, idempotencyKey: String): InvoiceMutationReceipt {
        val response = client.post("${baseUrl.trimEnd('/')}/invoices/$id/revise") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(body)
        }
        response.requireApiSuccess("Could not revise invoice: HTTP ${response.status.value}")
        return response.body<InvoiceMutationReceipt>()
    }

    // Detail fields are decoded independently from the paginated list contract.
    suspend fun getInvoiceById(id: String): InvoiceDetailDto {
        val response = client.get("${baseUrl.trimEnd('/')}/invoices/$id")
        response.requireApiSuccess("Could not load invoice: HTTP ${response.status.value}")
        return response.body<InvoiceDetailDto>()
    }
}
