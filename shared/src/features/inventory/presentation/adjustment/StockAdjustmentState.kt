package org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.InventoryBalanceDto

internal val MaximumStockQuantity = DecimalNumber.of(9_007_199_254_740_991L)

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
    /** The typed change, or null when it is not a decimal with at most six decimals. */
    val change: DecimalNumber? get() = DecimalNumber.parse(quantity)?.takeIf { it.decimalPlaces <= 6 }

    fun validationError(selectedId: String?): String? {
        val current = balance
        val change = change
        val result = if (current != null && change != null) current.quantity + change else null
        val range = -MaximumStockQuantity..MaximumStockQuantity
        val rangeError =
            if (allowNegativeStock == false) "The resulting stock quantity must be non-negative and within range."
            else "The resulting stock quantity must be within range."
        return when {
            selectedId == null -> "Select a product."
            current == null || current.product.id != selectedId || stockLoading -> "Load the current stock before adjusting."
            !current.product.isActive -> "This product is archived."
            change == null || change.isZero || change !in range -> "Enter a non-zero quantity change with up to 6 decimal places."
            current.quantity !in range -> rangeError
            result == null || result !in range -> rangeError
            allowNegativeStock == false && result.isNegative -> rangeError
            reason !in reasons || reason == "REVERSAL" -> "Select an adjustment reason."
            reason in listOf("OPENING_BALANCE", "STOCK_RECEIVED", "RETURNED") && change.isNegative -> "This reason requires a positive quantity change."
            reason in listOf("DAMAGED", "LOST", "SOLD") && change.isPositive -> "This reason requires a negative quantity change."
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
