package org.example.ktckmp.features.invoices.data

import org.example.ktckmp.core.network.requireApiSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import org.example.ktckmp.features.invoices.data.dto.*
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode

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
                "invoiceNumber" to query.invoiceNumber, "status" to query.status,
                "paymentStatus" to query.paymentStatus, "customerName" to query.customerName,
                "issueFrom" to query.issueFrom, "issueTo" to query.issueTo,
            ).forEach { (key, value) -> if (value.isNotBlank()) parameter(key, value.trim()) }
            if (query.overdue) parameter("overdue", true)
        }

        if (response.status == HttpStatusCode.Unauthorized) {
            error("Your session expired, Please Sign in again")
        }

        response.requireApiSuccess("Could not load invoices: HTTP ${response.status.value}")

        return response.body<InvoicePageDto>()
    }

    // v1 detail contract is separate from the legacy list row.
    suspend fun getInvoiceById(id: String): InvoiceDetailDto {
        val response = client.get("${baseUrl.trimEnd('/')}/invoices/$id")
        response.requireApiSuccess("Could not load invoice: HTTP ${response.status.value}")
        return response.body<InvoiceDetailDto>()
    }
}
