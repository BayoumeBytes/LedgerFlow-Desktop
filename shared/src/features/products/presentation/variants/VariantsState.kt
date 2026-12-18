package org.bayoumebytes.ledgerflow.features.products.presentation.variants

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.features.colors.data.dto.ColorDto
import org.bayoumebytes.ledgerflow.features.products.data.dto.*

/** One row of the add-variants form. A picked library color sets [colorId]; typing a code clears it. */
data class VariantFormRow(
    val colorId: String? = null,
    val colorCode: String = "",
    val colorName: String = "",
    val unitPrice: String = "",
    val costPrice: String = "",
    val openingQuantity: String = "",
) {
    fun validationError(): String? {
        val opening = openingQuantity.trim().takeIf { it.isNotEmpty() }?.let { DecimalNumber.parse(it) }
        return when {
            colorId == null && colorCode.isBlank() -> "Pick a library color or enter a color code for every row."
            listOf(unitPrice, costPrice).any { it.isNotBlank() && !MoneyInput.matches(it.trim()) } -> "Prices must be non-negative decimal amounts."
            openingQuantity.isNotBlank() && (opening == null || opening.isNegative || opening.decimalPlaces > 6) ->
                "Opening quantity must be zero or positive with up to 6 decimal places."
            else -> null
        }
    }

    fun toRow(): NewVariantRow = NewVariantRow(
        colorId = colorId,
        colorCode = colorCode.trim().takeIf { colorId == null },
        colorName = colorName.trim().takeIf { colorId == null && it.isNotEmpty() },
        unitPrice = unitPrice.trim().ifEmpty { null },
        costPrice = costPrice.trim().ifEmpty { null },
        openingQuantity = openingQuantity.trim().takeIf { it.isNotEmpty() }?.let { DecimalNumber.parse(it) }?.takeIf { it.isPositive },
    )

    private companion object { val MoneyInput = Regex("[0-9]+(\\.[0-9]+)?") }
}

data class VariantsState(
    val page: Int = 1,
    val includeArchived: Boolean = false,
    val loading: Boolean = false,
    val result: VariantPageDto? = null,
    val error: String? = null,
    val saving: Boolean = false,
    val actionError: String? = null,
    val rows: List<VariantFormRow> = listOf(VariantFormRow()),
    val formError: String? = null,
    val bulkResult: VariantBulkResult? = null,
    /** Row whose library color is being picked. */
    val pickingRow: Int? = null,
    val colorQuery: String = "",
    val colorMatches: List<ColorDto> = emptyList(),
    val colorError: String? = null,
)
