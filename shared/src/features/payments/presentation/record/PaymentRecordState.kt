package org.bayoumebytes.ledgerflow.features.payments.presentation.record

import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits

data class PayableInvoice(val id: String, val number: String, val currency: String, val amountDue: String) {
    companion object {
        fun from(invoice: InvoiceDetailDto): PayableInvoice? =
            from(invoice.id, invoice.invoiceNumber, invoice.status, invoice.currency, invoice.totals.amountDue)

        fun from(invoice: InvoiceListItemDto): PayableInvoice? =
            from(invoice.id, invoice.invoiceNumber, invoice.status, invoice.currency, invoice.amountDue)

        private fun from(id: String, number: String?, status: String?, currency: String, due: String?): PayableInvoice? {
            if (status != "ISSUED" || due == null || (paymentUnits(due, currency, enforceReceiptMaximum = false) ?: 0) <= 0) return null
            return PayableInvoice(id, number ?: id, currency, due)
        }
    }
}

data class PaymentRecordState(
    val amount: String = "", val method: String = "CASH", val reference: String = "", val notes: String = "",
    val invoices: List<PayableInvoice> = emptyList(), val invoice: PayableInvoice? = null,
    val invoicesLoading: Boolean = false, val invoiceError: String? = null,
    val saving: Boolean = false, val locked: Boolean = false, val error: String? = null,
) {
    val amountError: String?
        get() {
            val selected = invoice ?: return "Select an invoice."
            val received = paymentUnits(amount, selected.currency)
            if (received == null || received <= 0) return "Enter a positive payment amount in the selected currency."
            val due = paymentUnits(selected.amountDue, selected.currency, enforceReceiptMaximum = false)
            if (due == null || received > due) return "Payment cannot exceed the remaining invoice balance."
            return null
        }

    fun validationError(): String? {
        amountError?.let { return it }
        if (reference.length > 255 || notes.length > 2000) return "Reference must be at most 255 characters and notes at most 2000."
        return null
    }
}
