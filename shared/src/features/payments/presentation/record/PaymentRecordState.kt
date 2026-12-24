package org.bayoumebytes.ledgerflow.features.payments.presentation.record

import org.bayoumebytes.ledgerflow.features.customers.data.dto.OpeningBalanceDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.defaultOpeningAllocation
import org.bayoumebytes.ledgerflow.features.payments.presentation.openingAllocationError
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentAmountText
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.InvoicePaymentTender
import org.bayoumebytes.ledgerflow.features.payments.data.dto.RecordInvoicePaymentRequest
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
    val tenderCurrency: String? = null,
    val secondAmount: String? = null,
    val unallocatedOnly: Boolean = false,
    /** The customer's payable opening balance, when the payment may settle it. */
    val opening: OpeningBalanceDto? = null,
    val applyOpening: Boolean = false,
    /** Typed amount for the opening balance; null while it follows the default. */
    val openingAmount: String? = null,
    val saving: Boolean = false, val locked: Boolean = false, val error: String? = null,
) {
    val currency: String get() = tenderCurrency ?: invoice?.currency ?: "USD"
    val secondCurrency: String get() = if (currency == "USD") "LBP" else "USD"
    val amountError: String? get() = if (invoice == null && !unallocatedOnly) "Select an invoice." else validateAmount(amount, currency)
    val effectiveOpeningAmount: String get() = openingAmount ?: defaultOpeningAllocation(amount, currency, opening)
    val openingAmountError: String? get() = if (!applyOpening) null
        else openingAllocationError(effectiveOpeningAmount, currency, paymentUnits(amount, currency), opening)
    val secondAmountError: String? get() = secondAmount?.let { validateAmount(it, secondCurrency) }

    /** The part of a single tender above the invoice balance; only known when both share a currency. */
    val excessAmount: String? get() {
        val selected = invoice?.takeIf { it.currency == currency && secondAmount == null } ?: return null
        val due = paymentUnits(selected.amountDue, currency, enforceReceiptMaximum = false) ?: return null
        val paid = paymentUnits(amount, currency) ?: return null
        return if (paid > due) paymentAmountText(paid - due, currency) else null
    }

    // An amount above the invoice balance is allowed; the server applies the excess elsewhere or keeps it as credit.
    private fun validateAmount(value: String, currency: String): String? {
        val units = paymentUnits(value, currency)
        if (units == null || units <= 0) return "Enter a positive payment amount in the selected currency."
        return if (invoice == null && !unallocatedOnly) "Select an invoice." else null
    }

    fun validationError(): String? {
        amountError?.let { return it }
        secondAmountError?.let { return it }
        openingAmountError?.let { return it }
        if (reference.length > 255 || notes.length > 2000) return "Reference must be at most 255 characters and notes at most 2000."
        return null
    }

    internal fun toRequest(): RecordInvoicePaymentRequest {
        val reference = reference.trim().takeIf { it.isNotEmpty() }
        val notes = notes.trim().takeIf { it.isNotEmpty() }
        return RecordInvoicePaymentRequest(buildList {
            add(InvoicePaymentTender(currency, amount.trim(), method, reference, notes))
            secondAmount?.let { add(InvoicePaymentTender(secondCurrency, it.trim(), method, reference, notes)) }
        })
    }
}
