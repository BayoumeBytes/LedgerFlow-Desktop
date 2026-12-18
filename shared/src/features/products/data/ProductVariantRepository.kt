package org.bayoumebytes.ledgerflow.features.products.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.products.data.dto.*

class ProductVariantRepository(private val client: HttpClient, private val baseUrl: String) {
    private fun variants(productId: String) = "${baseUrl.trimEnd('/')}/products/$productId/variants"

    suspend fun getVariants(
        productId: String,
        query: String = "",
        page: Int = 1,
        pageSize: Int = 25,
        includeArchived: Boolean = false,
    ): VariantPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get(variants(productId)) {
            if (query.isNotBlank()) parameter("q", query.trim())
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("includeArchived", includeArchived)
        }
        response.requireApiSuccess("Could not load variants: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun createVariants(productId: String, rows: List<NewVariantRow>, idempotencyKey: String): VariantBulkResult {
        require(rows.size in 1..500)
        val response = client.post("${variants(productId)}/bulk") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(rows)
        }
        response.requireApiSuccess("Could not add variants: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun archive(productId: String, variantId: String) {
        val response = client.post("${variants(productId)}/$variantId/archive")
        response.requireApiSuccess("Could not archive variant: HTTP ${response.status.value}")
    }

    suspend fun unarchive(productId: String, variantId: String) {
        val response = client.post("${variants(productId)}/$variantId/unarchive")
        response.requireApiSuccess("Could not restore variant: HTTP ${response.status.value}")
    }
}
