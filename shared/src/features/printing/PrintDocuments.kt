package org.bayoumebytes.ledgerflow.features.printing

import com.conamobile.pdfkmp.pdf
import com.conamobile.pdfkmp.style.PdfColor
import com.conamobile.pdfkmp.unit.dp
import com.conamobile.pdfkmp.unit.sp
import com.conamobile.pdfkmp.layout.PageBreakStrategy
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentListItemDto
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository
import org.bayoumebytes.ledgerflow.features.statements.data.dto.CustomerStatementDto
import org.bayoumebytes.ledgerflow.features.statements.data.dto.StatementEntryDto
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

data class GeneratedPdf(val bytes: ByteArray, val title: String, val fileName: String)

private val Ink = PdfColor.fromRgb(0x24364B)
private val MutedInk = PdfColor.fromRgb(0x65758B)
private val PaleBlue = PdfColor.fromRgb(0xEDF3F8)

private fun money(amount: String?, currency: String?): String =
    listOfNotNull(currency?.takeIf(String::isNotBlank), amount?.takeIf(String::isNotBlank)).joinToString(" ").ifBlank { "—" }

private fun safeFilePart(value: String): String =
    value.map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '_' }.joinToString("")

suspend fun buildInvoicePdf(
    invoice: InvoiceDetailDto,
    payments: PaymentRepository,
    client: HttpClient,
): GeneratedPdf {
    val allPayments = mutableListOf<PaymentListItemDto>()
    var page = 1
    while (true) {
        coroutineContext.ensureActive()
        val result = payments.invoicePayments(invoice.id, page)
        allPayments += result.data
        if (!result.pagination.hasNextPage) break
        check(page < 100_000 && page < result.pagination.totalPages) { "Invoice payment history is too large." }
        page++
    }

    val logoBytes = invoice.company?.logoUrl?.takeIf(String::isNotBlank)?.let { url ->
        val resolvedUrl = when {
            url.startsWith("http://") || url.startsWith("https://") -> url
            url.startsWith("/api/v1/") -> ApiConfig.BASE_URL.substringBefore("/api/v1") + url
            url.startsWith('/') -> ApiConfig.BASE_URL.substringBefore("/api/v1") + url
            else -> ApiConfig.BASE_URL.trimEnd('/') + "/" + url
        }
        client.get(resolvedUrl).body<ByteArray>()
    }

    val document = pdf {
        defaultPageBreakStrategy = PageBreakStrategy.Slice
        metadata { title = "Invoice ${invoice.invoiceNumber ?: invoice.id}" }
        page {
            column {
                if (logoBytes != null) image(bytes = logoBytes, width = 96.dp, height = 48.dp)
                row {
                    column {
                        text(invoice.company?.name ?: "") { fontSize = 22.sp; bold = true; color = Ink }
                        invoice.company?.address?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 10.sp; color = MutedInk } }
                        invoice.company?.phone?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 10.sp; color = MutedInk } }
                        invoice.company?.email?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 10.sp; color = MutedInk } }
                    }
                    column {
                        text("INVOICE") { fontSize = 24.sp; bold = true; color = Ink }
                        text("# ${invoice.invoiceNumber ?: "—"}") { fontSize = 13.sp; bold = true }
                        text("Date: ${invoice.dates?.issueDate ?: "—"}") { fontSize = 10.sp; color = MutedInk }
                        text("Due: ${invoice.dates?.dueDate ?: "—"}") { fontSize = 10.sp; color = MutedInk }
                    }
                }
                divider(color = PaleBlue, thickness = 1.dp)
                text("BILL TO") { fontSize = 9.sp; bold = true; color = MutedInk }
                text(invoice.customer?.name ?: "—") { fontSize = 15.sp; bold = true; color = Ink }
                invoice.customer?.address?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 10.sp } }
                invoice.customer?.phone?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 10.sp } }
                invoice.customer?.email?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 10.sp } }

                text("ITEM                                      QTY      PRICE                  AMOUNT") {
                    fontSize = 9.sp; bold = true; color = Ink
                }
                invoice.items.sortedBy { it.position ?: Int.MAX_VALUE }.forEach { item ->
                    text("${item.description ?: "—"}  ·  ${item.quantity ?: "—"} × ${money(item.unitPrice, invoice.currency)}  =  ${money(item.amount ?: item.subtotal ?: item.total, invoice.currency)}") {
                        fontSize = 10.sp
                    }
                }
                column {
                    text("Subtotal  ${money(invoice.totals.subtotal, invoice.currency)}") { fontSize = 10.sp }
                    if (invoice.totals.discount != null) text("Discount  ${money(invoice.totals.discount, invoice.currency)}") { fontSize = 10.sp }
                    if (invoice.totals.tax != null) text("Tax  ${money(invoice.totals.tax, invoice.currency)}") { fontSize = 10.sp }
                    text("Total  ${money(invoice.totals.total, invoice.currency)}") { fontSize = 14.sp; bold = true; color = Ink }
                    if (invoice.totals.credited != null) text("Credited  ${money(invoice.totals.credited, invoice.currency)}") { fontSize = 10.sp }
                    text("Paid  ${money(invoice.totals.paid, invoice.currency)}") { fontSize = 10.sp }
                    text("AMOUNT DUE  ${money(invoice.totals.amountDue, invoice.currency)}") { fontSize = 17.sp; bold = true; color = Ink }
                }
                if (allPayments.isNotEmpty()) {
                    text("PAYMENT HISTORY") { fontSize = 11.sp; bold = true; color = Ink }
                    text("Date  ·  Method  ·  Received  ·  Applied") { fontSize = 9.sp; bold = true; color = Ink }
                    allPayments.forEach { receipt ->
                        receipt.allocations.filter { it.invoiceId == invoice.id }.forEach { allocation ->
                            text("${receipt.paidAt?.substringBefore('T') ?: "—"}  ·  ${receipt.paymentMethod ?: "—"}  ·  ${money(allocation.paymentAmount, receipt.currency)}  ·  ${money(allocation.invoiceAmount, allocation.invoiceCurrency)}") {
                                fontSize = 9.sp
                            }
                        }
                    }
                }
                invoice.company?.invoiceFooter?.takeIf(String::isNotBlank)?.let {
                    text(it) { fontSize = 9.sp; color = MutedInk }
                }
            }
        }
    }
    val title = "Invoice ${invoice.invoiceNumber ?: invoice.id}"
    return GeneratedPdf(
        bytes = document.toByteArray(),
        title = title,
        fileName = "invoice-${safeFilePart(invoice.invoiceNumber ?: invoice.id)}.pdf",
    )
}

suspend fun buildCustomerStatementPdf(
    repository: StatementRepository,
    customerId: String,
    from: String,
    to: String,
): GeneratedPdf {
    val first = repository.getStatement(customerId, from, to, page = 1)
    val cutoff = first.cutoff
    val entries = first.entries.toMutableList()
    var page = 1
    var pagination = first.pagination
    while (pagination?.hasNextPage == true) {
        coroutineContext.ensureActive()
        check(page < 100_000 && page < (pagination?.totalPages ?: 0)) { "Customer statement has too many pages." }
        check(!cutoff.isNullOrBlank()) { "The server did not return a statement cutoff for consistent pagination." }
        page++
        val next = repository.getStatement(customerId, from, to, page, cutoff)
        entries += next.entries
        pagination = next.pagination
    }

    val document = pdf {
        defaultPageBreakStrategy = PageBreakStrategy.Slice
        metadata { title = "Customer statement ${first.customer?.name ?: customerId}" }
        page {
            column {
                text("CUSTOMER STATEMENT") { fontSize = 22.sp; bold = true; color = Ink }
                text(first.customer?.name ?: "—") { fontSize = 16.sp; bold = true; color = Ink }
                text("Period: ${first.period?.from ?: from} – ${first.period?.to ?: to}  ·  ${first.period?.timezone ?: "UTC"}") {
                    fontSize = 10.sp; color = MutedInk
                }
                text("Opening balance  ${money(first.summary?.openingBalance, first.accountingCurrency)}") { fontSize = 11.sp }
                text("Total debits  ${money(first.summary?.totalDebits, first.accountingCurrency)}") { fontSize = 11.sp }
                text("Total credits  ${money(first.summary?.totalCredits, first.accountingCurrency)}") { fontSize = 11.sp }
                text("DATE  ·  REFERENCE / TYPE  ·  DEBIT  ·  CREDIT  ·  BALANCE") { fontSize = 9.sp; bold = true; color = Ink }
                entries.forEach { entry ->
                    text("${entry.date ?: entry.effectiveAt?.substringBefore('T') ?: "—"}  ·  ${entry.reference?.takeIf(String::isNotBlank) ?: entry.description ?: entry.sourceType ?: entry.type ?: "—"}  ·  ${money(entry.debit, first.accountingCurrency)}  ·  ${money(entry.credit, first.accountingCurrency)}  ·  ${money(entry.balance, first.accountingCurrency)}") {
                        fontSize = 9.sp
                    }
                }
                text("Closing balance  ${money(first.summary?.closingBalance, first.accountingCurrency)}") {
                    fontSize = 15.sp; bold = true; color = Ink
                }
            }
        }
    }
    val title = "Statement ${first.customer?.name ?: customerId}"
    return GeneratedPdf(
        bytes = document.toByteArray(),
        title = title,
        fileName = "statement-${safeFilePart(customerId)}-$from-$to.pdf",
    )
}
