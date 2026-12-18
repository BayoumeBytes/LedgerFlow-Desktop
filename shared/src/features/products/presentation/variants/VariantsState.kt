package org.bayoumebytes.ledgerflow.features.products.presentation.variants

import org.bayoumebytes.ledgerflow.features.products.data.dto.*

/** One row of the add-variants form. A picked saved color sets [colorId]; typing a code clears it. */
data class VariantFormRow(
    val colorId: String? = null,
    val colorCode: String = "",
    val colorName: String = "",
    val unitPrice: String = "",
    val costPrice: String = "",
) {
    fun validationError(): String? = when {
        colorId == null && colorCode.isBlank() -> "Pick a library color or enter a color code for every row."
        listOf(unitPrice, costPrice).any { it.isNotBlank() && !MoneyInput.matches(it.trim()) } -> "Prices must be non-negative decimal amounts."
        else -> null
    }

    fun toRow(): NewVariantRow = NewVariantRow(
        colorId = colorId,
        colorCode = colorCode.trim().takeIf { colorId == null },
        colorName = colorName.trim().takeIf { colorId == null && it.isNotEmpty() },
        unitPrice = unitPrice.trim().ifEmpty { null },
        costPrice = costPrice.trim().ifEmpty { null },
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
)
