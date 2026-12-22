package org.bayoumebytes.ledgerflow.features.customers.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.patch
import org.bayoumebytes.ledgerflow.features.customers.data.dto.UpdateCustomerRequest
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CreateCustomerRequest
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerPageDto

import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerBalanceDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoicePageDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentPageDto

class CustomerRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getCustomers(
        page: Int = 1,
        pageSize: Int = 20,
        search: String = "",
        /** Only the archived-customers list opts in; pickers and forms keep the default (active only). */
        archived: Boolean = false,
    ): CustomerPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get("${baseUrl.trimEnd('/')}/customers") {
            parameter("page", page)
            parameter("pageSize", pageSize)
            if (search.isNotBlank()) parameter("search", search.trim())
            if (archived) parameter("archived", true)
        }
        response.requireApiSuccess("Could not load customers: HTTP ${response.status.value}")
        return response.body<CustomerPageDto>()
    }

    suspend fun createCustomer(request: CreateCustomerRequest): CustomerDto {
        val response = client.post("${baseUrl.trimEnd('/')}/customers") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not create customer: HTTP ${response.status.value}")
        return response.body<CustomerDto>()
    }

    suspend fun getCustomerById(id: String): CustomerDto {
        require(id.isNotBlank())
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$id")
        response.requireApiSuccess("Could not load customer details: HTTP ${response.status.value}")
        return response.body<CustomerDto>()
    }

    suspend fun getBalance(id: String): CustomerBalanceDto {
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$id/balance")
        response.requireApiSuccess("Could not load customer balance: HTTP ${response.status.value}")
        return response.body<CustomerBalanceDto>()
    }

    suspend fun getInvoices(id: String, includeVoided: Boolean = false): InvoicePageDto {
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$id/invoices") {
            parameter("page", 1)
            parameter("pageSize", 5)
            if (includeVoided) parameter("includeVoided", "true")
        }
        response.requireApiSuccess("Could not load customer invoices: HTTP ${response.status.value}")
        return response.body<InvoicePageDto>()
    }

    suspend fun getPayments(id: String): PaymentPageDto {
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$id/payments") {
            parameter("page", 1)
            parameter("pageSize", 5)
        }
        response.requireApiSuccess("Could not load customer payments: HTTP ${response.status.value}")
        return response.body<PaymentPageDto>()
    }

    suspend fun updateCustomer(id: String, request: UpdateCustomerRequest): CustomerDto {
        val response = client.patch("${baseUrl.trimEnd('/')}/customers/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not update customer: HTTP ${response.status.value}")
        return response.body<CustomerDto>()
    }

    /** Idempotent. Invoices, payments and ledger history are kept. */
    suspend fun archiveCustomer(id: String): CustomerDto = changeArchive(id, "archive", "archive customer")

    suspend fun restoreCustomer(id: String): CustomerDto = changeArchive(id, "restore", "restore customer")

    private suspend fun changeArchive(id: String, action: String, label: String): CustomerDto {
        require(id.isNotBlank())
        val response = client.post("${baseUrl.trimEnd('/')}/customers/$id/$action")
        response.requireApiSuccess("Could not $label: HTTP ${response.status.value}")
        return response.body<CustomerDto>().also { CustomerArchiveEvents.changed() }
    }
}
