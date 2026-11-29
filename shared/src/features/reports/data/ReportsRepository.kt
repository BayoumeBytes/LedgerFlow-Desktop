package org.bayoumebytes.ledgerflow.features.reports.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.reports.data.dto.ReportsDto

class ReportsRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getReports(from: String, to: String): ReportsDto {
        val response = client.get("${baseUrl.trimEnd('/')}/reports") {
            parameter("from", from)
            parameter("to", to)
        }
        response.requireApiSuccess("Could not load reports: HTTP ${response.status.value}")
        return response.body<ReportsDto>()
    }
}
