package org.example.ktckmp.features.customers.presentation.detail

import org.example.ktckmp.features.customers.data.dto.CustomerDto
import org.example.ktckmp.features.customers.data.dto.CustomerBalanceDto
import org.example.ktckmp.features.invoices.data.dto.InvoicePageDto
import org.example.ktckmp.features.payments.data.dto.PaymentPageDto

data class CustomerDetailSection<T>(val loading: Boolean = true, val data: T? = null, val error: String? = null)

data class CustomerDetailState(
    val profile: CustomerDetailSection<CustomerDto> = CustomerDetailSection(),
    val balance: CustomerDetailSection<CustomerBalanceDto> = CustomerDetailSection(),
    val invoices: CustomerDetailSection<InvoicePageDto> = CustomerDetailSection(),
    val payments: CustomerDetailSection<PaymentPageDto> = CustomerDetailSection(),
)
