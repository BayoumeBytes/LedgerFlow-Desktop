package org.bayoumebytes.ledgerflow.features.customers.presentation

import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerBalanceDto
import org.bayoumebytes.ledgerflow.core.ui.balanceOrZero

internal fun String?.customerValue(): String = this?.takeIf { it.isNotBlank() } ?: "—"

internal fun CustomerDto.displayAddress(): String =
    listOfNotNull(addressLine?.takeIf { it.isNotBlank() }, city?.takeIf { it.isNotBlank() })
        .joinToString(", ").customerValue()

internal fun CustomerDto.displayCurrentBalance(): String = balanceOrZero(currentBalance?.amount, currentBalance?.currency)

internal fun CustomerBalanceDto.displayUnpaidBalance(): String = 
    balanceOrZero(summary?.outstandingReceivables, accountingCurrency)
