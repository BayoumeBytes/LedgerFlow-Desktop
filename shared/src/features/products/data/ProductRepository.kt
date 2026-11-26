package org.example.ktckmp.features.products.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import org.example.ktckmp.core.network.requireApiSuccess
import org.example.ktckmp.features.products.data.dto.ProductListItemDto
import org.example.ktckmp.features.products.data.dto.ProductPageDto

class ProductRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun getProducts(page: Int = 1, pageSize: Int = 100, search: String = ""): ProductPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get("${baseUrl.trimEnd('/')}/products") {
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("includeArchived", false)
            if (search.isNotBlank()) parameter("search", search.trim())
        }
        response.requireApiSuccess("Could not load products: HTTP ${response.status.value}")
        return response.body<ProductPageDto>()
    }

    /** No low-stock server filter exists. Scan pages, retaining only matching summaries. */
    suspend fun getStockAttention(): List<ProductListItemDto> {
        val products = mutableListOf<ProductListItemDto>()
        var pageNumber = 1
        while (true) {
            val page = getProducts(page = pageNumber)
            check(page.pagination.page == pageNumber) { "Unexpected product pagination." }
            products += page.data.filter { it.isActive && it.tracksStock && it.isLowStock }
            if (!page.pagination.hasNextPage) break
            check(pageNumber < 100_000 && pageNumber < page.pagination.totalPages) {
                "Unexpected product pagination."
            }
            pageNumber++
        }
        return products.distinctBy { it.id }
    }
}
