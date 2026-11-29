package org.bayoumebytes.ledgerflow.features.payments.presentation.record

import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerBalanceDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits

data class PaymentAllocationDraft(val invoice: InvoiceListItemDto, val amount: String = "")
data class PaymentRecordState(
    val currency: String = "USD", val amount: String = "", val method: String = "CASH",
    val reference: String = "", val notes: String = "",
    val invoices: List<InvoiceListItemDto> = emptyList(), val allocations: List<PaymentAllocationDraft> = emptyList(),
    val invoicesLoading: Boolean = false, val invoiceError: String? = null,
    val balance: CustomerBalanceDto? = null,
    val saving: Boolean = false, val locked: Boolean = false, val blocked: Boolean = false, val error: String? = null,
) {
    fun validationError(customerSelected: Boolean, allocationOnly: Boolean): String? {
        val received = paymentUnits(amount, currency)
        if (!customerSelected) return "Select a customer."
        if (received == null || received <= 0) return "Enter a positive payment amount in the selected currency."
        if (method !in listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")) return "Select a valid payment method."
        if (reference.length > 255 || notes.length > 2000) return "Reference must be at most 255 characters and notes at most 2000."
        if (allocationOnly && allocations.isEmpty()) return "Select at least one invoice allocation."
        if (allocations.size > 50) return "A receipt supports at most 50 allocations per request."
        var available = received
        for (allocation in allocations) {
            val units = paymentUnits(allocation.amount, currency)
            val due = paymentUnits(allocation.invoice.amountDue, currency, enforceReceiptMaximum = false)
            if (allocation.invoice.currency != currency || units == null || units <= 0 || due == null || units > due || units > available)
                return "Allocation amounts must fit the invoice balance and available payment funds."
            available -= units
        }
        return null
    }
}
