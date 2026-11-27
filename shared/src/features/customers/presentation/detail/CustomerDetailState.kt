package org.example.ktckmp.features.customers.presentation.detail

import org.example.ktckmp.features.customers.data.dto.CustomerDto

data class CustomerDetailState(
    val loading: Boolean = true,
    val customer: CustomerDto? = null,
    val error: String? = null,
)
