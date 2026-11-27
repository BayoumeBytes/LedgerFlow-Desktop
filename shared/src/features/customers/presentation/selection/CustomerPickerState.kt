package org.example.ktckmp.features.customers.presentation.selection

import org.example.ktckmp.core.network.PaginationDto
import org.example.ktckmp.features.customers.data.dto.CustomerDto

data class CustomerPickerState(
    val input: String = "",
    val search: String = "",
    val customers: List<CustomerDto> = emptyList(),
    val selected: CustomerDto? = null,
    val pagination: PaginationDto? = null,
    val loading: Boolean = false,
    val error: String? = null,
)
