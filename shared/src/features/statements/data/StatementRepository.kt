package org.bayoumebytes.ledgerflow.features.statements.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.statements.data.dto.CustomerStatementDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerBalanceDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoicePageDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentPageDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.CompanyProfileDto
import kotlinx.serialization.Serializable

class StatementRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getStatement(customerId: String, from: String, to: String, page: Int = 1, cutoff: String? = null, includeVoided: Boolean = false): CustomerStatementDto {
        require(from.isNotBlank() && to.isNotBlank() && from <= to)
        require(page in 1..100_000)
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$customerId/statement") {
            parameter("from", from)
            parameter("to", to)
            parameter("page", page)
            parameter("pageSize", 25)
            if (cutoff != null) parameter("cutoff", cutoff)
            if (includeVoided) parameter("includeVoided", "true")
        }
        response.requireApiSuccess("Could not load customer statement: HTTP ${response.status.value}")
        return response.body<CustomerStatementDto>()
    }

    suspend fun getCustomerBalance(customerId: String): CustomerBalanceDto {
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$customerId/balance")
        response.requireApiSuccess("Could not load customer balance: HTTP ${response.status.value}")
        return response.body<CustomerBalanceDto>()
    }

    suspend fun getCustomerInvoices(customerId: String, page: Int = 1, includeVoided: Boolean = false): InvoicePageDto {
        require(page in 1..100_000)
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$customerId/invoices") {
            parameter("page", page)
            parameter("pageSize", 100)
            if (includeVoided) parameter("includeVoided", "true")
        }
        response.requireApiSuccess("Could not load customer invoices: HTTP ${response.status.value}")
        return response.body<InvoicePageDto>()
    }

    suspend fun getCustomerProfile(customerId: String): CustomerDto {
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$customerId")
        response.requireApiSuccess("Could not load customer details: HTTP ${response.status.value}")
        return response.body<CustomerDto>()
    }

    suspend fun getCustomerPayments(customerId: String, page: Int = 1): PaymentPageDto {
        require(page in 1..100_000)
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$customerId/payments") {
            parameter("page", page)
            parameter("pageSize", 100)
        }
        response.requireApiSuccess("Could not load customer payments: HTTP ${response.status.value}")
        return response.body<PaymentPageDto>()
    }

    suspend fun getCompanyProfile(): CompanyProfileDto {
        val response = client.get("${baseUrl.trimEnd('/')}/companies")
        response.requireApiSuccess("Could not load company details: HTTP ${response.status.value}")
        return response.body<CompanyProfilesResponse>().data.firstOrNull()
            ?: error("No company profile is available for the active account.")
    }
}

@Serializable
private data class CompanyProfilesResponse(val data: List<CompanyProfileDto> = emptyList())
