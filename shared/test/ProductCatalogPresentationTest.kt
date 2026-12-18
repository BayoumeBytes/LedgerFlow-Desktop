package org.bayoumebytes.ledgerflow.features.products.presentation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.presentation.edit.newProductEditorState
import org.bayoumebytes.ledgerflow.features.products.presentation.list.ProductsListState

class ProductCatalogPresentationTest {
    private fun product(index: Int, category: String) = ProductListItemDto(
        "product-$index", "Keyboard $index", category, null, null,
        true, DecimalNumber.Zero, false, "KB-$index", null, "piece", "50.00", "USD", index != 26,
        "company-1", "2026-11-27T00:00:00Z", "2026-11-27T00:00:00Z",
    )

    @Test
    fun catalogSearchAndCategoryFilterCoverAllLoadedPages() {
        val records = (1..26).map { product(it, if (it <= 25) "Electronics" else "Office") }
        val state = ProductsListState(products = records, loading = false)
        assertEquals(25, state.rows.size)
        assertEquals(2, state.totalPages)
        assertEquals(listOf("Electronics", "Office"), state.categories)
        assertEquals("product-26", state.copy(search = "kb-26").rows.single().id)
        assertEquals("product-26", state.copy(category = "Office").rows.single().id)
        assertFalse(state.copy(category = "Office").rows.single().isActive)
        assertTrue(state.copy(category = "Electronics", search = "KB-26").rows.isEmpty())
    }

    @Test
    fun newProductUsesStringPricesAndOptionalCatalogFieldsWithoutStock() {
        val form = newProductEditorState().copy(name = " Wireless keyboard ", price = "50.00")
        assertNull(form.validationError())
        val body = Json.parseToJsonElement(Json.encodeToString(form.toRequest())).jsonObject
        assertEquals("Wireless keyboard", body.getValue("name").jsonPrimitive.content)
        assertEquals("50.00", body.getValue("unitPrice").jsonPrimitive.content)
        assertTrue(body.getValue("unitPrice").jsonPrimitive.isString)
        assertEquals("piece", body.getValue("unit").jsonPrimitive.content)
        assertEquals("USD", body.getValue("currency").jsonPrimitive.content)
        assertFalse("sku" in body)
        assertEquals(JsonNull, body["category"])
        assertEquals(JsonNull, body["costPrice"])
        assertEquals(JsonNull, body["lowStockThreshold"])
        assertFalse("quantity" in body)
        assertFalse("companyId" in body)
    }

    @Test
    fun createRequiresNameAndPriceButNotSkuCategoryCostOrThreshold() {
        val empty = newProductEditorState()
        assertNotNull(empty.validationError())
        val form = empty.copy(name = "Item", price = "0.00")
        assertNull(form.validationError())
        assertNotNull(form.copy(price = "-1.00").validationError())
        assertNotNull(form.copy(threshold = "1.5").validationError())
    }
}
