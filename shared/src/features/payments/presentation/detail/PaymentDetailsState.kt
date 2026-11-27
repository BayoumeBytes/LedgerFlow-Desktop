package org.example.ktckmp.features.payments.presentation.detail

import org.example.ktckmp.features.payments.data.dto.*
import org.example.ktckmp.features.customers.data.dto.*

data class PaymentDetailsState(
    val loading: Boolean = true, val payment: PaymentDetailDto? = null, val error: String? = null,
    val customer: CustomerDto? = null, val balance: CustomerBalanceDto? = null,
    val history: PaymentCorrectionPageDto? = null, val historyLoading: Boolean = true,
    val historyError: String? = null, val historyPage: Int = 1,
)
