package org.example.ktckmp.features.invoices.data

import org.example.ktckmp.core.network.requireApiSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import org.example.ktckmp.features.invoices.data.dto.*
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode

class InvoiceRepository(private val client: HttpClient, private val baseUrl: String) {

    suspend fun getInvoices(): List<InvoiceListItemDto> {

        val response = client.get("${baseUrl.trimEnd('/')}/invoice") {
            parameter("page", 1)
            parameter("limit", 5)
        }

        if (response.status == HttpStatusCode.Unauthorized) {
            error("Your session expired, Please Sign in again")
        }

        response.requireApiSuccess("Could not load invoices: HTTP ${response.status.value}")

        return response.body<List<InvoiceListItemDto>>()
    }

    // v1 detail contract is separate from the legacy list row.
    suspend fun getInvoiceById(id: String): InvoiceDetailDto {
        val response = client.get("${baseUrl.trimEnd('/')}/invoices/$id")
        response.requireApiSuccess("Could not load invoice: HTTP ${response.status.value}")
        return response.body<InvoiceDetailDto>()
    }
}
