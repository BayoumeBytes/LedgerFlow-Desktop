package org.example.ktckmp.features.corrections.presentation.creditnote

import org.example.ktckmp.core.network.PaginationDto
import org.example.ktckmp.features.invoices.data.dto.InvoiceDetailDto
import org.example.ktckmp.features.invoices.data.dto.InvoiceListItemDto

data class CreditNoteEditorState(
    val invoice: InvoiceDetailDto? = null,
    val invoices: List<InvoiceListItemDto> = emptyList(),
    val pagination: PaginationDto? = null, val invoiceSearch: String = "",
    val loading: Boolean = false, val loadingInvoice: Boolean = false,
    val reasonCode: String = "PRODUCT_RETURN", val reason: String = "", val restock: Boolean = false,
    val quantities: Map<String, String> = emptyMap(),
    val submitting: Boolean = false, val locked: Boolean = false,
    val stale: Boolean = false, val completed: Boolean = false,
    val error: String? = null,
)
