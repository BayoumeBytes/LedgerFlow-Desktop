package org.bayoumebytes.ledgerflow.features.statements.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.statements.data.dto.CustomerStatementDto

class StatementRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getStatement(customerId: String, from: String, to: String, page: Int = 1, cutoff: String? = null): CustomerStatementDto {
        require(from.isNotBlank() && to.isNotBlank() && from <= to)
        require(page in 1..100_000)
        val response = client.get("${baseUrl.trimEnd('/')}/customers/$customerId/statement") {
            parameter("from", from)
            parameter("to", to)
            parameter("page", page)
            parameter("pageSize", 25)
            if (cutoff != null) parameter("cutoff", cutoff)
        }
        response.requireApiSuccess("Could not load customer statement: HTTP ${response.status.value}")
        return response.body<CustomerStatementDto>()
    }
}
