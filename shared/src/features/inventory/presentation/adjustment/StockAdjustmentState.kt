package org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment

import org.bayoumebytes.ledgerflow.features.inventory.data.dto.InventoryBalanceDto

internal const val MaximumStockQuantity = 9_007_199_254_740_991L

data class StockAdjustmentState(
    val quantity: String = "",
    val reason: String = "",
    val notes: String = "",
    val reasons: List<String> = emptyList(),
    val reasonsLoading: Boolean = true,
    val stockLoading: Boolean = false,
    val balance: InventoryBalanceDto? = null,
    val saving: Boolean = false,
    val locked: Boolean = false,
    val error: String? = null,
    val allowNegativeStock: Boolean? = null,
) {
    fun validationError(selectedId: String?): String? {
        val current = balance
        val change = quantity.trim().toLongOrNull()
        val result = if (current != null && change != null) current.quantity + change else null
        val rangeError =
            if (allowNegativeStock == false) "The resulting stock quantity must be non-negative and within range."
            else "The resulting stock quantity must be within range."
        return when {
            selectedId == null -> "Select a product."
            current == null || current.product.id != selectedId || stockLoading -> "Load the current stock before adjusting."
            !current.product.isActive -> "This product is archived."
            change == null || change == 0L || change !in -MaximumStockQuantity..MaximumStockQuantity -> "Enter a non-zero whole quantity change."
            current.quantity !in -MaximumStockQuantity..MaximumStockQuantity -> rangeError
            result == null -> rangeError
            result !in -MaximumStockQuantity..MaximumStockQuantity -> rangeError
            allowNegativeStock == false && result !in 0..MaximumStockQuantity -> rangeError
            reason !in reasons || reason == "REVERSAL" -> "Select an adjustment reason."
            reason in listOf("OPENING_BALANCE", "STOCK_RECEIVED", "RETURNED") && change < 0 -> "This reason requires a positive quantity change."
            reason in listOf("DAMAGED", "LOST", "SOLD") && change > 0 -> "This reason requires a negative quantity change."
            reason == "OTHER" && notes.isBlank() -> "Add notes for the Other reason."
            notes.length > 2000 -> "Notes must be 2000 characters or fewer."
            else -> null
        }
    }
}

internal fun stockReasonLabel(reason: String): String = when (reason) {
    "OPENING_BALANCE" -> "Opening balance"
    "STOCK_RECEIVED" -> "Stock received"
    "DAMAGED" -> "Damaged"
    "LOST" -> "Lost"
    "STOCK_COUNT" -> "Stock count"
    "RETURNED" -> "Returned"
    "SOLD" -> "Sold"
    "OTHER" -> "Other"
    "REVERSAL" -> "Reversal"
    else -> reason
}
