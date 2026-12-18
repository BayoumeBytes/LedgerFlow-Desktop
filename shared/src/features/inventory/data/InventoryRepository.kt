package org.bayoumebytes.ledgerflow.features.inventory.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.*

class InventoryRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getReasons(): List<String> {
        val response = client.get("${baseUrl.trimEnd('/')}/inventory/reasons")
        response.requireApiSuccess("Could not load adjustment reasons: HTTP ${response.status.value}")
        return response.body<List<String>>().filter { it != "REVERSAL" }
    }

    suspend fun getBalance(productId: String): InventoryBalanceDto {
        val response = client.get("${baseUrl.trimEnd('/')}/inventory/products/$productId")
        response.requireApiSuccess("Could not load stock: HTTP ${response.status.value}")
        return response.body<InventoryBalanceDto>()
    }

    /** Every flat balance row; the server pages by product and expands variants inside each page. */
    suspend fun getAllBalances(includeArchived: Boolean = false): List<InventoryBalanceDto> {
        val rows = mutableListOf<InventoryBalanceDto>()
        var page = 1
        while (true) {
            val response = client.get("${baseUrl.trimEnd('/')}/inventory") {
                parameter("page", page)
                parameter("pageSize", 100)
                parameter("includeArchived", includeArchived)
            }
            response.requireApiSuccess("Could not load stock: HTTP ${response.status.value}")
            val body = response.body<InventoryPageDto>()
            rows += body.data
            if (!body.pagination.hasNextPage || page >= body.pagination.totalPages || page >= 100_000) return rows
            page++
        }
    }

    suspend fun getMovements(productId: String, page: Int = 1): InventoryMovementPageDto {
        require(page in 1..100_000)
        val response = client.get("${baseUrl.trimEnd('/')}/inventory/products/$productId/movements") {
            parameter("page", page)
            parameter("pageSize", 25)
        }
        response.requireApiSuccess("Could not load stock movements: HTTP ${response.status.value}")
        return response.body<InventoryMovementPageDto>()
    }

    suspend fun adjust(request: AdjustInventoryRequest, idempotencyKey: String): InventoryAdjustmentResult {
        val response = client.post("${baseUrl.trimEnd('/')}/inventory/adjustments") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not adjust stock: HTTP ${response.status.value}")
        return response.body<InventoryAdjustmentResult>()
    }
}
