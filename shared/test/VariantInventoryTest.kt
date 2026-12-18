package org.bayoumebytes.ledgerflow.features.inventory.presentation

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.*
import org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment.StockAdjustmentState
import org.bayoumebytes.ledgerflow.features.inventory.presentation.list.InventoryListState
import org.bayoumebytes.ledgerflow.features.products.data.dto.*
import org.bayoumebytes.ledgerflow.features.products.presentation.stock.StockAttentionState
import kotlin.test.*

class VariantInventoryTest {
    private val inventoryProduct = InventoryProductDto("p1", "Wood")
    private fun variant(id: String, quantity: String, active: Boolean = true, low: Boolean = false) = InventoryBalanceDto(
        inventoryProduct, DecimalNumber.of(quantity), isLowStock = low,
        variant = InventoryVariantDto(id, VariantColorDto("c-$id", "CODE-$id", "Name $id"), isActive = active),
    )
    private val rows = listOf(variant("v1", "10", low = true), variant("v2", "0.5"), variant("v3", "0", active = false))
    private val grouped = InventoryBalanceDto(inventoryProduct, DecimalNumber.of("10.5"), variants = rows)
    private val form = StockAdjustmentState(
        quantity = "-1", reason = "DAMAGED", reasons = listOf("DAMAGED"), reasonsLoading = false,
        balance = grouped, allowNegativeStock = false,
    )
    private val product = ProductListItemDto(
        "p1", "Wood", null, null, null, true, DecimalNumber.of("10.5"), true, null, null, "m", "5", "USD", true, "co", "", "", hasVariants = true,
    )

    @Test
    fun colorAdjustmentValidatesAgainstTheChosenColor() {
        assertEquals("Select a color.", form.validationError("p1"))
        assertEquals(listOf("v1", "v2"), form.variantOptions.map { it.variant?.id })
        assertNull(form.copy(selectedVariantId = "v1").validationError("p1"))
        // The total would cover one unit, but this color holds only half.
        assertNotNull(form.copy(selectedVariantId = "v2").validationError("p1"))
        assertNull(form.copy(selectedVariantId = "v2", quantity = "-0.5").validationError("p1"))
        assertEquals("Select a color.", form.copy(selectedVariantId = "v3").validationError("p1"))
    }

    @Test
    fun plainProductAdjustsItsOwnRow() {
        val plain = form.copy(balance = InventoryBalanceDto(inventoryProduct, DecimalNumber.of(2)))
        assertFalse(plain.isColorProduct)
        assertEquals(plain.balance, plain.row)
        assertNull(plain.validationError("p1"))
    }

    @Test
    fun listExpandsColorsAndHidesEmptyArchivedOnes() {
        val state = InventoryListState(products = listOf(product), loading = false, variantRows = mapOf("p1" to rows))
        assertEquals(listOf("v1", "v2"), state.tableRows.map { it.variant?.variant?.id })
        assertEquals(listOf("v1"), state.copy(filter = 1).tableRows.map { it.variant?.variant?.id })
        assertNull(state.copy(variantRows = emptyMap()).tableRows.single().variant)
        assertEquals(1, state.rows.size)
    }

    @Test
    fun attentionNamesEachLowColor() {
        val state = StockAttentionState(loading = false, products = listOf(product), lowVariants = mapOf("p1" to listOf(rows[0])))
        assertEquals("v1", state.rows.single().second?.variant?.id)
        assertNull(state.copy(lowVariants = emptyMap()).rows.single().second)
    }

    @Test
    fun statusKeepsNegativeStockAheadOfLowStock() {
        assertEquals("Negative stock", stockStatus(true, true, DecimalNumber.of("-0.000001"), true))
        assertEquals("Archived", stockStatus(false, true, DecimalNumber.Zero, true))
    }
}
