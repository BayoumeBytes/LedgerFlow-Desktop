package org.bayoumebytes.ledgerflow.features.customers.presentation.selection

import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

data class CustomerPickerState(
    val input: String = "",
    val search: String = "",
    val customers: List<CustomerDto> = emptyList(),
    val selected: CustomerDto? = null,
    val pagination: PaginationDto? = null,
    val loading: Boolean = false,
    val error: String? = null,
)
