package org.bayoumebytes.ledgerflow.features.invoices.data.dto

/** Description followed by the color snapshot stored on the line, so issued documents show the color. */
fun InvoiceDetailLineDto.descriptionWithColor(): String? {
    val code = colorCode?.takeIf(String::isNotBlank) ?: return description?.takeIf(String::isNotBlank)
    // A color created from an invoice is named after its code; do not print it twice.
    val color = listOfNotNull(code, colorName?.takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }).joinToString(" ")
    return listOfNotNull(description?.takeIf(String::isNotBlank), color).joinToString(" · ")
}
