package org.example.ktckmp.features.invoices

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.cookies.cookies
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess


class InvoiceApi(private val client: HttpClient, private val baseUrl: String) {

    suspend fun getInvoices(): List<InvoiceDto> {

        val response = client.get("${baseUrl.trimEnd('/')}/invoice") {
            parameter("page", 1)
            parameter("limit", 5)
        }

        if (response.status == HttpStatusCode.Unauthorized) {
            error("Your session expired, Please Sign in again")
        }

        check(response.status.isSuccess()) {
            "Could not load invoices: HTTP ${response.status.value}"
        }

        return response.body<List<InvoiceDto>>()
    }

    suspend fun getInvoiceById(id: String) {

    }
}