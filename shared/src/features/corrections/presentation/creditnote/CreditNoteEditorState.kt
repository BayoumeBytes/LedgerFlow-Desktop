package org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote

import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto

data class CreditNoteEditorState(
    val invoice: InvoiceDetailDto? = null,
    val invoices: List<InvoiceListItemDto> = emptyList(),
    val pagination: PaginationDto? = null, val invoiceSearch: String = "",
    val loading: Boolean = false, val loadingInvoice: Boolean = false,
    val reasonCode: String = "PRODUCT_RETURN", val reason: String = "",
    val quantities: Map<String, String> = emptyMap(),
    val previouslyCreditedQuantities: Map<String, String> = emptyMap(),
    val loadingCreditHistory: Boolean = false,
    val creditHistoryError: String? = null,
    val submitting: Boolean = false, val locked: Boolean = false,
    val stale: Boolean = false, val completed: Boolean = false,
    val error: String? = null,
) {
    /** Physical returns always request the server's linked stock-return operation when issued. */
    val restock: Boolean get() = reasonCode == "PRODUCT_RETURN"

    val quantityLabel: String get() = when (reasonCode) {
        "PRODUCT_RETURN" -> "Quantity to credit / return"
        "INCORRECT_QUANTITY" -> "Quantity not supplied"
        "SERVICE_CANCELLATION" -> "Quantity canceled"
        "DUPLICATE_INVOICE" -> "Quantity on duplicate invoice"
        else -> "Quantity to credit"
    }

    val quantityHint: String get() = when (reasonCode) {
        "PRODUCT_RETURN" -> "Enter the number of units to credit. For a return, this is also the number returned to stock when issued."
        "INCORRECT_QUANTITY" -> "Enter units billed but not supplied."
        "INCORRECT_PRICE", "DISCOUNT_ADJUSTMENT" -> "Credit uses the original line amount, not a price difference."
        "SERVICE_CANCELLATION" -> "Enter canceled service units."
        "DUPLICATE_INVOICE" -> "Enter units from the duplicate invoice."
        else -> "Enter the affected units."
    }

    val quantityGuidance: String get() = when (reasonCode) {
        "PRODUCT_RETURN" -> "Enter how many sellable units came back. Stock movement is recorded when you issue the credit note."
        "INCORRECT_QUANTITY" -> "Enter units that were billed but never supplied. This is a financial correction; it does not add stock."
        "INCORRECT_PRICE", "DISCOUNT_ADJUSTMENT" -> "Select the units to credit. The API calculates credit from original invoice lines; it cannot represent only a price or discount difference."
        "SERVICE_CANCELLATION" -> "Enter the canceled service quantity. This correction does not change stock."
        "DUPLICATE_INVOICE" -> "Credit the units on the duplicate invoice. This correction does not change stock."
        else -> "Select affected invoice quantities and explain why. This correction does not change stock."
    }
}
