package org.bayoumebytes.ledgerflow.features.colors.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.colors.data.dto.*

class ColorRepository(private val client: HttpClient, private val baseUrl: String) {
    private val colors get() = "${baseUrl.trimEnd('/')}/colors"

    suspend fun getColors(query: String = "", page: Int = 1, pageSize: Int = 25, includeArchived: Boolean = false): ColorPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get(colors) {
            if (query.isNotBlank()) parameter("q", query.trim())
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("includeArchived", includeArchived)
        }
        response.requireApiSuccess("Could not load colors: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun getColor(id: String): ColorDto {
        val response = client.get("$colors/$id")
        response.requireApiSuccess("Could not load color: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun createColor(request: CreateColorRequest, idempotencyKey: String): ColorCreateResult {
        val response = client.post(colors) {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not create color: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun updateColor(id: String, request: UpdateColorRequest): ColorDto {
        val response = client.patch("$colors/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not update color: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun restoreColor(id: String): ColorDto {
        val response = client.patch("$colors/$id") {
            contentType(ContentType.Application.Json)
            setBody(ColorActiveRequest(true))
        }
        response.requireApiSuccess("Could not restore color: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun archiveColor(id: String) {
        val response = client.post("$colors/$id/archive")
        response.requireApiSuccess("Could not archive color: HTTP ${response.status.value}")
    }

    suspend fun createColors(request: ColorBulkRequest, idempotencyKey: String): ColorBulkResult {
        val response = client.post("$colors/bulk") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not import colors: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun importColors(request: ColorImportRequest, idempotencyKey: String): ColorBulkResult {
        val response = client.post("$colors/import") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not import colors: HTTP ${response.status.value}")
        return response.body()
    }
}
