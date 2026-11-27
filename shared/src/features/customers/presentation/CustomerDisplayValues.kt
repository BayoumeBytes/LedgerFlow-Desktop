package org.example.ktckmp.features.customers.presentation

import org.example.ktckmp.features.customers.data.dto.CustomerDto
import org.example.ktckmp.core.ui.balanceOrZero

internal fun String?.customerValue(): String = this?.takeIf { it.isNotBlank() } ?: "—"

internal fun CustomerDto.displayAddress(): String =
    listOfNotNull(addressLine?.takeIf { it.isNotBlank() }, city?.takeIf { it.isNotBlank() })
        .joinToString(", ").customerValue()

internal fun CustomerDto.displayCurrentBalance(): String = balanceOrZero(currentBalance?.amount, currentBalance?.currency)
