@file:OptIn(
    io.ktor.utils.io.InternalAPI::class,
    kotlinx.coroutines.ExperimentalCoroutinesApi::class,
)

package org.bayoumebytes.ledgerflow.features.products

import io.ktor.client.HttpClient
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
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
        val requestTimes = mutableListOf<Long>()
        client {
            attempts++
            requestTimes += testScheduler.currentTime
            if (attempts < 3) HttpStatusCode.ServiceUnavailable to """{"title":"Temporarily unavailable"}"""
            else HttpStatusCode.OK to page(1, false)
        }.use { http ->
            assertEquals(1, ProductRepository(http, "https://example.test").getProducts(pageSize = 25).data.size)
        }
        assertEquals(3, attempts)
        assertEquals(0L, requestTimes[0])
        assertEquals(300L, requestTimes[1])
        assertEquals(900L, requestTimes[2])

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
    fun pickerFetchesNextProductPageOnlyWhenRequested() = runBlocking {
        val requestedPages = mutableListOf<Int>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            client { request ->
                val requestedPage = request.url.parameters["page"]!!.toInt()
                requestedPages += requestedPage
                HttpStatusCode.OK to page(requestedPage, hasNext = requestedPage == 1)
            }.use { http ->
                val picker = ProductPicker(ProductRepository(http, "https://example.test"), scope)
                picker.ensureLoaded()
                withTimeout(5_000) { picker.state.first { !it.loading } }
                assertEquals(1, requestedPages.size)
                assertEquals(1, requestedPages[0])
                assertEquals(1, picker.state.value.products.size)
                assertEquals("product-1", picker.state.value.products[0].id)

                picker.loadMore()
                withTimeout(5_000) { picker.state.first { !it.loading } }
                assertEquals(2, requestedPages.size)
                assertEquals(1, requestedPages[0])
                assertEquals(2, requestedPages[1])
                assertEquals(2, picker.state.value.products.size)
                assertEquals("product-1", picker.state.value.products[0].id)
                assertEquals("product-2", picker.state.value.products[1].id)
                assertTrue(picker.state.value.pagination?.hasNextPage == false)
            }
        } finally {
            scope.cancel()
        }
    }
}
