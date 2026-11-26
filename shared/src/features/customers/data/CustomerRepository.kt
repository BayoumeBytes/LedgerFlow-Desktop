package org.example.ktckmp.features.customers.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.example.ktckmp.core.network.requireApiSuccess
import org.example.ktckmp.features.customers.data.dto.CustomerPageDto

class CustomerRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getCustomers(
        page: Int = 1,
        pageSize: Int = 20,
        search: String = "",
    ): CustomerPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get("${baseUrl.trimEnd('/')}/customers") {
            parameter("page", page)
            parameter("pageSize", pageSize)
            if (search.isNotBlank()) parameter("search", search.trim())
        }
        response.requireApiSuccess("Could not load customers: HTTP ${response.status.value}")
        return response.body<CustomerPageDto>()
    }
}
