package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.descriptionWithColor

/** Only map known values. Never infer customer account balances from a single invoice. */
internal fun InvoiceDetailDto.toDocumentState(): InvoiceDocumentState {
    fun String?.value() = this?.takeIf { it.isNotBlank() } ?: "—"
    fun String?.money() = this?.takeIf { it.isNotBlank() }?.display(currency) ?: "—"
    val hasCredit = (corrections?.creditNoteCount ?: 0) > 0 || totals.credited
        ?.trim()?.takeIf { it.isNotEmpty() }
        ?.let { !it.matches(Regex("[+-]?0+(\\.0+)?")) } == true
    return InvoiceDocumentState(
        companyName = company?.name.value(),
        companyAddress = company?.address.value(),
        companyEmail = company?.email.value(),
        companyPhone = company?.phone.value(),
        footer = company?.invoiceFooter.value(),
        number = invoiceNumber.value(),
        customerName = customer?.name.value(),
        customerAddress = customer?.address.value(),
        customerPhone = customer?.phone.value(),
        description = description?.takeIf { it.isNotBlank() },
        issueDate = dates?.issueDate.value(),
        dueDate = dates?.dueDate.value(),
        lines = items.sortedBy { it.position ?: Int.MAX_VALUE }.map {
            listOf(it.descriptionWithColor().value(), it.quantity.value(), it.unitPrice.money(), (it.amount ?: it.subtotal ?: it.total).money())
        }.ifEmpty { listOf(listOf("—", "—", "—", "—")) },
        subtotal = totals.subtotal.money(), discount = totals.discount.money(),
        tax = totals.tax.money(), total = totals.total.money(),
        credited = if (hasCredit) invoiceCreditChange(totals.credited, currency) else null,
        netTotal = if (hasCredit) totals.netTotal.money() else null,
        paid = totals.paid.money(), remaining = totals.amountDue.money(),
        notes = notes.value(),
        previousBalance = previousCustomerBalance(
            customerAccount?.previousBalanceAtIssue, customerAccount?.accountingCurrency,
        ),
        currentBalance = accountMoney(customerAccount?.currentBalance, customerAccount?.accountingCurrency) ?: "—",
    )
}

/** Map only known fields; server totals are never recomputed. */
internal fun InvoiceListItemDto.toDocumentState(companyName: String = "—") = InvoiceDocumentState(
    companyName = companyName,
    number = invoiceNumber ?: "—",
    customerName = customerName,
    issueDate = issueDate ?: "—",
    dueDate = dueDate,
    total = total.display(currency),
    remaining = amountDue.display(currency),
)

private fun previousCustomerBalance(amount: String?, currency: String?): String {
    val value = amount?.trim()?.takeIf { it.isNotEmpty() } ?: return "0"
    if (value.matches(Regex("[-+]?0+(\\.0+)?"))) return "0"
    return accountMoney(value, currency) ?: "0"
}

private fun accountMoney(amount: String?, currency: String?): String? {
    val value = amount?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return currency?.takeIf { it.isNotBlank() }?.let { value.display(it) } ?: value
}
