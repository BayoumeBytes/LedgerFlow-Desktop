package org.example.ktckmp.features.payments.presentation.list

import org.example.ktckmp.features.payments.data.PaymentListQuery
import org.example.ktckmp.features.payments.data.dto.PaymentPageDto

data class PaymentsListState(
    val query: PaymentListQuery,
    val page: Int = 1,
    val loading: Boolean = true,
    val result: PaymentPageDto? = null,
    val error: String? = null,
    val totals: Map<String, String>? = null,
    val totalsLoading: Boolean = true,
    val totalsError: String? = null,
)
