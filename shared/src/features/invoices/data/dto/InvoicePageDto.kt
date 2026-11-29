package org.bayoumebytes.ledgerflow.features.invoices.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class InvoicePageDto(
    val data: List<InvoiceListItemDto>,
    val pagination: PaginationDto,
)

