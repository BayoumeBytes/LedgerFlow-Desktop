package org.bayoumebytes.ledgerflow.features.customers.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class CustomerPageDto(val data: List<CustomerDto>, val pagination: PaginationDto)
