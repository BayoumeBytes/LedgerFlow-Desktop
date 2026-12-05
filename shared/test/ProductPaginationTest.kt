@file:OptIn(io.ktor.utils.io.InternalAPI::class)

package org.bayoumebytes.ledgerflow.features.products

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineBase
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpRequestData
import io.ktor.client.engine.HttpResponseData
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.presentation.selection.ProductPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ProductPaginationTest {
    private class Engine(
        private val action: suspend (HttpRequestData) -> Pair<HttpStatusCode, String>,
    ) : HttpClientEngineBase("product-pagination-test") {
        override val config = HttpClientEngineConfig()

        override suspend fun execute(data: HttpRequestData): HttpResponseData {
            val (status, body) = action(data)
            return HttpResponseData(
                status,
                GMTDate(),
                headersOf(HttpHeaders.ContentType, "application/json"),
                HttpProtocolVersion.HTTP_1_1,
                ByteReadChannel(body.encodeToByteArray()),
                callContext(),
            )
        }
    }

    private fun client(action: suspend (HttpRequestData) -> Pair<HttpStatusCode, String>) =
        HttpClient(Engine(action)) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }

    private fun page(page: Int, hasNext: Boolean) = """
        {"data":[{
          "id":"product-$page","name":"Product $page","category":"General",
          "costPrice":null,"lowStockThreshold":null,"tracksStock":false,
          "quantity":0,"isLowStock":false,"sku":null,"description":null,
          "unit":"piece","unitPrice":"10.00","currency":"USD","isActive":true,
          "companyId":"company-1","createdAt":"2026-12-01T00:00:00Z",
          "updatedAt":"2026-12-01T00:00:00Z"
        }],"pagination":{
          "page":$page,"pageSize":25,"total":26,"totalPages":2,"hasNextPage":$hasNext
        }}
    """.trimIndent()

    @Test
    fun retriesTransientProductReadButDoesNotRetryClientErrors() = runTest {
        var attempts = 0
        client {
            attempts++
            if (attempts == 1) HttpStatusCode.ServiceUnavailable to """{"title":"Temporarily unavailable"}"""
            else HttpStatusCode.OK to page(1, false)
        }.use { http ->
            assertEquals(1, ProductRepository(http, "https://example.test").getProducts(pageSize = 25).data.size)
        }
        assertEquals(2, attempts)

        attempts = 0
        client {
            attempts++
            HttpStatusCode.BadRequest to """{"title":"Invalid request"}"""
        }.use { http ->
            assertFailsWith<ApiHttpException> {
                ProductRepository(http, "https://example.test").getProducts(pageSize = 25)
            }
        }
        assertEquals(1, attempts)
    }

    @Test
    fun pickerFetchesNextProductPageOnlyWhenRequested() = runTest {
        val requestedPages = mutableListOf<Int>()
        client { request ->
            val requestedPage = request.url.parameters["page"]!!.toInt()
            requestedPages += requestedPage
            HttpStatusCode.OK to page(requestedPage, hasNext = requestedPage == 1)
        }.use { http ->
            val picker = ProductPicker(ProductRepository(http, "https://example.test"), this)
            picker.ensureLoaded()
            runCurrent()
            assertEquals(listOf(1), requestedPages)
            assertEquals(listOf("product-1"), picker.state.value.products.map { it.id })

            picker.loadMore()
            runCurrent()
            assertEquals(listOf(1, 2), requestedPages)
            assertEquals(listOf("product-1", "product-2"), picker.state.value.products.map { it.id })
            assertTrue(picker.state.value.pagination?.hasNextPage == false)
        }
    }
}
