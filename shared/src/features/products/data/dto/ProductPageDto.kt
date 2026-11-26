package org.example.ktckmp.features.products.data.dto

import kotlinx.serialization.Serializable
import org.example.ktckmp.core.network.PaginationDto

@Serializable
data class ProductPageDto(
    val data: List<ProductListItemDto>,
    val pagination: PaginationDto,
)
