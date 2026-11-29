package org.bayoumebytes.ledgerflow.features.invoices.presentation.list

import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

data class InvoiceListState(
    val loading: Boolean = false,
    val invoices: List<InvoiceListItemDto> = emptyList(),
    val error: String? = null,
    val pagination: PaginationDto? = null,
)
