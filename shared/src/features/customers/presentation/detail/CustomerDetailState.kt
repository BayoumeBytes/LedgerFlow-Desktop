package org.bayoumebytes.ledgerflow.features.customers.presentation.detail

import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerBalanceDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoicePageDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentPageDto

data class CustomerDetailSection<T>(val loading: Boolean = true, val data: T? = null, val error: String? = null)

data class CustomerDetailState(
    val profile: CustomerDetailSection<CustomerDto> = CustomerDetailSection(),
    val balance: CustomerDetailSection<CustomerBalanceDto> = CustomerDetailSection(),
    val invoices: CustomerDetailSection<InvoicePageDto> = CustomerDetailSection(),
    val payments: CustomerDetailSection<PaymentPageDto> = CustomerDetailSection(),
    /** An archive or restore request is in flight; its button stays disabled. */
    val archiveBusy: Boolean = false,
    val archiveError: String? = null,
    /** Related invoices also list voided ones. */
    val showVoided: Boolean = false,
)
