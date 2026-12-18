package org.bayoumebytes.ledgerflow.features.products.data.dto

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProductPageDtoTest {
    private val response = """
        {
          "data": [{
            "id": "product-1",
            "name": "Wireless keyboard",
            "category": "Electronics",
            "costPrice": "30.00",
            "lowStockThreshold": 5,
            "tracksStock": true,
            "quantity": 0,
            "isLowStock": true,
            "sku": "KB-001",
            "description": null,
            "unit": "piece",
            "unitPrice": "50.00",
            "currency": "USD",
            "isActive": true,
            "companyId": "company-1",
            "createdAt": "2026-11-25T23:27:48.011Z",
            "updatedAt": "2026-11-25T23:27:48.011Z"
          }],
          "pagination": {
            "page": 1, "pageSize": 25, "total": 1,
            "totalPages": 1, "hasNextPage": false
          }
        }
    """.trimIndent()

    @Test
    fun decodesZeroStockAndKeepsPricesAsDecimalStrings() {
        val page = Json.decodeFromString<ProductPageDto>(response)
        val product = page.data.single()
        assertEquals(DecimalNumber.Zero, product.quantity)
        assertEquals(DecimalNumber.of(5), product.lowStockThreshold)
        assertTrue(product.isLowStock)
        assertTrue(product.tracksStock)
        assertTrue(product.isActive)
        assertEquals("50.00", product.unitPrice)
        assertEquals("30.00", product.costPrice)
        assertNull(product.description)
        assertEquals(1L, page.pagination.total)
    }

    @Test
    fun acceptsNullableCatalogueFields() {
        val nullable = response
            .replace("\"Electronics\"", "null")
            .replace("\"30.00\"", "null")
            .replace("\"KB-001\"", "null")
            .replace("\"lowStockThreshold\": 5", "\"lowStockThreshold\": null")
        val product = Json.decodeFromString<ProductPageDto>(nullable).data.single()
        assertNull(product.category)
        assertNull(product.costPrice)
        assertNull(product.sku)
        assertNull(product.lowStockThreshold)
    }

    @Test
    fun decodesFractionalProductQuantity() {
        val fractional = response.replace("\"quantity\": 0", "\"quantity\": 4.5")
        val product = Json.decodeFromString<ProductPageDto>(fractional).data.single()
        assertEquals(DecimalNumber.of("4.5"), product.quantity)
    }

    @Test
    fun decodesEmptyProductsPage() {
        val page = Json.decodeFromString<ProductPageDto>("""
            {"data":[],"pagination":{
              "page":1,"pageSize":100,"total":0,"totalPages":0,"hasNextPage":false
            }}
        """.trimIndent())
        assertTrue(page.data.isEmpty())
        assertEquals(0L, page.pagination.total)
    }
}
