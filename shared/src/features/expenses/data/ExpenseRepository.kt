package org.bayoumebytes.ledgerflow.features.expenses.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.expenses.data.dto.CreateExpenseRequest
import org.bayoumebytes.ledgerflow.features.expenses.data.dto.ExpenseDto
import org.bayoumebytes.ledgerflow.features.expenses.data.dto.ExpensePageDto

class ExpenseRepository(private val client: HttpClient, baseUrl: String) {
    private val root = baseUrl.trimEnd('/')

    suspend fun list(
        from: String,
        to: String,
        page: Int = 1,
        method: String = "",
        category: String = "",
    ): ExpensePageDto {
        require(page in 1..100_000)
        val response = client.get("$root/expenses") {
            parameter("page", page)
            parameter("pageSize", 25)
            if (from.isNotBlank()) parameter("from", from)
            if (to.isNotBlank()) parameter("to", to)
            if (method.isNotBlank()) parameter("paymentMethod", method)
            if (category.isNotBlank()) parameter("category", category.trim())
        }
        response.requireApiSuccess("Could not load expenses: HTTP ${response.status.value}")
        return response.body<ExpensePageDto>()
    }

    suspend fun create(request: CreateExpenseRequest, idempotencyKey: String): ExpenseDto {
        require(idempotencyKey.isNotBlank() && idempotencyKey.length <= 128)
        val response = client.post("$root/expenses") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not save expense: HTTP ${response.status.value}")
        return response.body<ExpenseDto>()
    }
}
