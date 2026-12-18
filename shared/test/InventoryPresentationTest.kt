package org.bayoumebytes.ledgerflow.features.inventory.presentation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.*
import org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment.StockAdjustmentState
import org.bayoumebytes.ledgerflow.features.inventory.presentation.list.InventoryListState
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.presentation.edit.toEditorState

class InventoryPresentationTest {
    private fun product(id: String, name: String = "Keyboard", sku: String = "KB-001", active: Boolean = true) = ProductListItemDto(
        id, name, "Electronics", "30.00", DecimalNumber.of(5), true, DecimalNumber.of(1), true, sku,
        null, "piece", "50.00", "USD", active, "company-1", "2026-11-25T00:00:00Z", "2026-11-25T00:00:00Z",
    )
    private val stock = InventoryBalanceDto(InventoryProductDto("product-1", "Keyboard"), DecimalNumber.of(10))

    @Test
    fun localSearchFindsNameAndSkuAcrossPagesAndFiltersArchivedProducts() {
        val catalog = (1..26).map { product("product-$it", "Keyboard $it", "KB-$it", active = it != 26) }
        val state = InventoryListState(products = catalog, loading = false)
        assertEquals(25, state.rows.size)
        assertEquals(2, state.totalPages)
        assertEquals("product-26", state.copy(search = "kb-26").rows.single().id)
        assertEquals("product-26", state.copy(filter = 2).rows.single().id)
        assertEquals(25, state.copy(filter = 1).filtered.size)
        assertEquals("product-10", state.copy(search = "KEYBOARD 10").rows.single().id)
    }

    @Test
    fun adjustmentUsesSignedNumericQuantityAndExpectedStockWithoutCatalogEdits() {
        val request = AdjustInventoryRequest("product-1", DecimalNumber.of("-3.000001"), "DAMAGED", DecimalNumber.of("10.5"), "Damaged in transit")
        val json = Json.parseToJsonElement(Json.encodeToString(request)).jsonObject
        assertEquals(setOf("productId", "quantityChange", "reason", "expectedQuantity", "notes"), json.keys)
        assertFalse(json.getValue("quantityChange").jsonPrimitive.isString)
        assertEquals("-3.000001", json.getValue("quantityChange").jsonPrimitive.content)
        assertEquals("10.5", json.getValue("expectedQuantity").jsonPrimitive.content)
    }

    @Test
    fun adjustmentValidatesNonzeroSixDecimalsReasonSignAndAvailableStock() {
        val form = StockAdjustmentState(quantity = "-3", reason = "DAMAGED", reasons = listOf("DAMAGED", "STOCK_RECEIVED", "OTHER"), reasonsLoading = false, balance = stock, allowNegativeStock = false)
        assertNull(form.validationError("product-1"))
        assertNotNull(form.copy(quantity = "0").validationError("product-1"))
        assertNull(form.copy(quantity = "-1.5").validationError("product-1"))
        assertNotNull(form.copy(quantity = "-1.0000001").validationError("product-1"))
        assertNotNull(form.copy(quantity = "-10.000001").validationError("product-1"))
        assertNotNull(form.copy(quantity = "-11").validationError("product-1"))
        assertNull(form.copy(quantity = "-11", allowNegativeStock = true).validationError("product-1"))
        assertNull(form.copy(quantity = "-11", allowNegativeStock = null).validationError("product-1"))
        assertNotNull(form.copy(reason = "STOCK_RECEIVED").validationError("product-1"))
        assertNotNull(form.copy(reason = "OTHER").validationError("product-1"))
        assertNull(form.copy(reason = "OTHER", notes = "Recount").validationError("product-1"))
    }

    @Test
    fun catalogPatchKeepsExactMoneyAndCannotChangeStockOrHistoricalInvoices() {
        val form = product("product-1").toEditorState().copy(price = "55.50", cost = "", threshold = "", category = "")
        assertNull(form.validationError())
        val json = Json.parseToJsonElement(Json.encodeToString(form.toRequest())).jsonObject
        assertEquals("55.50", json.getValue("unitPrice").jsonPrimitive.content)
        assertTrue(json.getValue("unitPrice").jsonPrimitive.isString)
        assertEquals(JsonNull, json["costPrice"])
        assertEquals(JsonNull, json["lowStockThreshold"])
        assertEquals(JsonNull, json["category"])
        assertFalse("quantity" in json)
        assertFalse("tracksStock" in json)
        assertFalse("invoices" in json)
    }
}
