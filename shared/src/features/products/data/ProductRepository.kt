package org.bayoumebytes.ledgerflow.features.products.data

import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductCatalogRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductPageDto

class ProductRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getProducts(page: Int = 1, pageSize: Int = 100, includeArchived: Boolean = false): ProductPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get("${baseUrl.trimEnd('/')}/products") {
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("includeArchived", includeArchived)
        }
        response.requireApiSuccess("Could not load products: HTTP ${response.status.value}")
        return response.body<ProductPageDto>()
    }

    /** Fetch every catalog page so local name/SKU search never misses later pages. */
    suspend fun getAllProducts(includeArchived: Boolean = false): List<ProductListItemDto> {
        val records = mutableListOf<ProductListItemDto>()
        var pageNumber = 1
        while (true) {
            val page = getProducts(page = pageNumber, includeArchived = includeArchived)
            check(page.pagination.page == pageNumber) { "Unexpected product pagination." }
            records += page.data
            if (!page.pagination.hasNextPage) break
            check(pageNumber < 100_000 && pageNumber < page.pagination.totalPages) { "Unexpected product pagination." }
            pageNumber++
        }
        return records.distinctBy { it.id }
    }

    suspend fun getProductById(id: String): ProductListItemDto {
        val response = client.get("${baseUrl.trimEnd('/')}/products/$id")
        response.requireApiSuccess("Could not load product: HTTP ${response.status.value}")
        return response.body<ProductListItemDto>()
    }

    suspend fun createProduct(request: ProductCatalogRequest, idempotencyKey: String): ProductListItemDto {
        val response = client.post("${baseUrl.trimEnd('/')}/products") {
            contentType(ContentType.Application.Json)
            header("Idempotency-Key", idempotencyKey)
            setBody(request)
        }
        response.requireApiSuccess("Could not create product: HTTP ${response.status.value}")
        return response.body<ProductListItemDto>()
    }

    suspend fun updateProduct(id: String, request: ProductCatalogRequest): ProductListItemDto {
        val response = client.patch("${baseUrl.trimEnd('/')}/products/$id") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not update product: HTTP ${response.status.value}")
        return response.body<ProductListItemDto>()
    }

    suspend fun getStockAttention(): List<ProductListItemDto> =
        getAllProducts().filter { it.isActive && it.tracksStock && it.isLowStock }
}
