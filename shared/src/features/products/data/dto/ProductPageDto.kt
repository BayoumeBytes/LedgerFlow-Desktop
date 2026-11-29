package org.bayoumebytes.ledgerflow.features.products.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class ProductPageDto(
    val data: List<ProductListItemDto>,
    val pagination: PaginationDto,
)
