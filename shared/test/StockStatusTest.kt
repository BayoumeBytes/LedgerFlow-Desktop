package org.bayoumebytes.ledgerflow.features.inventory.presentation

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import kotlin.test.*

class StockStatusTest {
    @Test
    fun statusKeepsNegativeStockAheadOfLowStock() {
        assertEquals("Negative stock", stockStatus(true, true, DecimalNumber.of("-0.000001"), true))
        assertEquals("Archived", stockStatus(false, true, DecimalNumber.Zero, true))
    }
}
