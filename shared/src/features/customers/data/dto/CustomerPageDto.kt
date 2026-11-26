package org.example.ktckmp.features.customers.data.dto

import kotlinx.serialization.Serializable
import org.example.ktckmp.core.network.PaginationDto

@Serializable
data class CustomerPageDto(val data: List<CustomerDto>, val pagination: PaginationDto)
