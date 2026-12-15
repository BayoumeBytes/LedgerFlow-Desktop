package org.bayoumebytes.ledgerflow.features.printing

import com.conamobile.pdfkmp.pdf
import com.conamobile.pdfkmp.style.PdfColor
import com.conamobile.pdfkmp.style.TableColumn
import com.conamobile.pdfkmp.style.TableBorder
import com.conamobile.pdfkmp.geometry.PageSize
import com.conamobile.pdfkmp.geometry.Padding
import com.conamobile.pdfkmp.unit.dp
import com.conamobile.pdfkmp.unit.sp
import com.conamobile.pdfkmp.layout.PageBreakStrategy
import com.conamobile.pdfkmp.layout.*
import com.conamobile.pdfkmp.dsl.*
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentListItemDto
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToLong
import kotlin.math.abs

data class GeneratedPdf(val bytes: ByteArray, val title: String, val fileName: String)

private val Ink = PdfColor.fromRgb(0x24364B)
private val MutedInk = PdfColor.fromRgb(0x65758B)
private val PaleBlue = PdfColor.fromRgb(0xEDF3F8)
private val Rule = PdfColor.fromRgb(0xD9DEE3)
private val StatementGreen = PdfColor.fromRgb(0x10352F)
private val StatementStripe = PdfColor.fromRgb(0xF1F5F3)


fun Double.format2(): String {
    val cents = (this * 100).roundToLong()
    val sign = if (cents < 0) "-" else ""
    val absCents = abs(cents)
    return "$sign${absCents / 100}.${(absCents % 100).toString().padStart(2, '0')}"
}
private fun money(amount: String?, currency: String?): String =
    listOfNotNull(currency?.takeIf(String::isNotBlank), amount?.takeIf(String::isNotBlank)).joinToString(" ").ifBlank { "—" }

private fun safeFilePart(value: String): String =
    value.map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '_' }.joinToString("")

private fun label(english: String, arabic: String, isArabic: Boolean): String =
    if (isArabic) arabic else english

suspend fun buildInvoicePdf(
    invoice: InvoiceDetailDto,
    payments: PaymentRepository,
    client: HttpClient,
    isArabic: Boolean = false,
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
        metadata { title = "${label("Invoice", "فاتورة", isArabic)} ${invoice.invoiceNumber ?: invoice.id}" }
        page(size = PageSize.A4) {
            padding = Padding.symmetric(horizontal = 32.dp, vertical = 32.dp)
            column(spacing = 10.dp) {
                row(
                    spacing = 12.dp,
                    horizontalArrangement = HorizontalArrangement.SpaceBetween,
                    verticalAlignment = VerticalAlignment.Center,
                ) {
                    weighted(1f) {
                        if (logoBytes != null) image(bytes = logoBytes, width = 112.dp, height = 64.dp)
                    }
                    weighted(1f) {
                        column(horizontalAlignment = HorizontalAlignment.End) {
                            text(label("INVOICE", "فاتورة", isArabic)) { fontSize = 16.sp; color = MutedInk }
                            text(invoice.company?.name ?: "") { fontSize = 10.sp; bold = true; color = Ink }
                            invoice.company?.address?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = MutedInk } }
                            invoice.company?.phone?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = MutedInk } }
                            invoice.company?.email?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = MutedInk } }
                        }
                    }
                }
                divider(color = Rule, thickness = 0.7.dp)

                table(
                    columns = listOf(TableColumn.Weight(1f), TableColumn.Weight(1f)),
                    border = TableBorder.None,
                    cellPadding = Padding.all(8.dp),
                ) {
                    row(background = PaleBlue) {
                        cell {
                            text(label("BILL TO", "إلى", isArabic)) { fontSize = 10.sp; bold = true; color = Ink }
                            text(invoice.customer?.name ?: "—") { fontSize = 12.sp; color = Ink }
                            invoice.customer?.address?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 9.sp } }
                            invoice.customer?.phone?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 9.sp } }
                            invoice.customer?.email?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 9.sp } }
                        }
                        cell {
                            row(horizontalArrangement = HorizontalArrangement.SpaceBetween) {
                                column(horizontalAlignment = HorizontalAlignment.End) {
                                    text(label("Invoice #", "رقم الفاتورة", isArabic)) { fontSize = 10.sp; bold = true }
                                    text(label("Date", "التاريخ", isArabic)) { fontSize = 10.sp; bold = true }
                                }
                                column(horizontalAlignment = HorizontalAlignment.End) {
                                    text(invoice.invoiceNumber ?: "—") { fontSize = 10.sp }
                                    text(invoice.dates?.issueDate ?: "—") { fontSize = 10.sp }
                                }
                            }
                        }
                    }
                }

                table(
                    columns = listOf(TableColumn.Weight(5f), TableColumn.Weight(1.5f), TableColumn.Weight(2f), TableColumn.Weight(2f)),
                    border = TableBorder.None,
                    cellPadding = Padding.symmetric(horizontal = 5.dp, vertical = 4.dp),
                ) {
                    header {
                        cell(label("Item", "الصنف", isArabic)) { bold = true; color = Ink }
                        cell(label("Qty", "الكمية", isArabic), horizontalAlignment = HorizontalAlignment.End) { bold = true; color = Ink }
                        cell(label("Price", "السعر", isArabic), horizontalAlignment = HorizontalAlignment.End) { bold = true; color = Ink }
                        cell(label("Amount", "المبلغ", isArabic), horizontalAlignment = HorizontalAlignment.End) { bold = true; color = Ink }
                    }
                    invoice.items.sortedBy { it.position ?: Int.MAX_VALUE }.forEach { item ->
                        row {
                            cell {
                                text(item.description?.takeIf(String::isNotBlank) ?: "—") { bold = true; fontSize = 9.sp }
                                item.unit?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = MutedInk } }
                            }
                            cell(item.quantity ?: "—", horizontalAlignment = HorizontalAlignment.End) { fontSize = 9.sp }
                            cell(money(item.unitPrice, invoice.currency), horizontalAlignment = HorizontalAlignment.End) { fontSize = 9.sp }
                            cell(money(item.amount ?: item.subtotal ?: item.total, invoice.currency), horizontalAlignment = HorizontalAlignment.End) { fontSize = 9.sp }
                        }
                    }
                }

                divider(color = Rule, thickness = 0.7.dp)
                row(horizontalArrangement = HorizontalArrangement.End) {
                    column {
                        fun totalLine(label: String, value: String, strong: Boolean = false) {
                            row(horizontalArrangement = HorizontalArrangement.SpaceBetween, spacing = 32.dp) {
                                text(label) { fontSize = 10.sp; bold = strong }
                                text(value) { fontSize = 10.sp; bold = strong }
                            }
                        }
                        totalLine(label("Subtotal", "الإجمالي الفرعي", isArabic), money(invoice.totals.subtotal, invoice.currency))
                        invoice.totals.discount?.let { totalLine(label("Discount", "الخصم", isArabic), money(it, invoice.currency)) }
                        invoice.totals.tax?.let { totalLine(label("Tax", "الضريبة", isArabic), money(it, invoice.currency)) }
                        totalLine(label("Total", "الإجمالي", isArabic), money(invoice.totals.total, invoice.currency), strong = true)
                        if (allPayments.isNotEmpty()) {
                            allPayments.forEach { receipt ->
                                receipt.allocations.filter { it.invoiceId == invoice.id }.forEach { allocation ->
                                    totalLine("${label("Paid on", "مدفوع بتاريخ", isArabic)} ${receipt.paidAt?.substringBefore('T') ?: "—"}", money(allocation.invoiceAmount, allocation.invoiceCurrency))
                                }
                            }
                        } else if (invoice.totals.paid != null) {
                            totalLine(label("Paid", "المدفوع", isArabic), money(invoice.totals.paid, invoice.currency))
                        }
                        spacer(height = 8.dp)
                        card(background = PaleBlue, cornerRadius = 0.dp, padding = Padding.all(12.dp)) {
                            column(horizontalAlignment = HorizontalAlignment.End) {
                                text(label("Amount Due", "المبلغ المستحق", isArabic)) { fontSize = 10.sp; color = MutedInk }
                                text(money(invoice.totals.amountDue, invoice.currency)) { fontSize = 18.sp; color = Ink }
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
    val title = "${label("Invoice", "فاتورة", isArabic)} ${invoice.invoiceNumber ?: invoice.id}"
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
    isArabic: Boolean = false,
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
    val balanceSnapshot = repository.getCustomerBalance(customerId)
    val customerProfile = repository.getCustomerProfile(customerId)
    val company = repository.getCompanyProfile()
    val invoices = mutableListOf<org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto>()
    var invoicePage = 1
    while (true) {
        coroutineContext.ensureActive()
        val result = repository.getCustomerInvoices(customerId, invoicePage)
        invoices += result.data
        if (!result.pagination.hasNextPage) break
        check(invoicePage < 100_000 && invoicePage < result.pagination.totalPages) { "Customer has too many invoices to print." }
        invoicePage++
    }
    val payments = mutableListOf<PaymentListItemDto>()
    var paymentPage = 1
    while (true) {
        coroutineContext.ensureActive()
        val result = repository.getCustomerPayments(customerId, paymentPage)
        payments += result.data.filter { it.status == null || it.status == "POSTED" }
        if (!result.pagination.hasNextPage) break
        check(paymentPage < 100_000 && paymentPage < result.pagination.totalPages) { "Customer has too many payments to print." }
        paymentPage++
    }

    val customerName = customerProfile.name?.takeIf(String::isNotBlank)
        ?: first.customer?.name?.takeIf(String::isNotBlank) ?: "—"
    val periodFrom = first.period?.from ?: from
    val periodTo = first.period?.to ?: to
    val paymentsInPeriod = payments.filter { payment ->
        val date = payment.paidAt?.substringBefore('T')
        date == null || date in periodFrom..periodTo
    }
    val closing = balanceSnapshot.summary?.netBalance
        ?: first.summary?.closingBalance ?: entries.lastOrNull()?.balance.orEmpty()
    val totalUnpaid = balanceSnapshot.summary?.outstandingReceivables
        ?: first.summary?.closingBalance ?: entries.lastOrNull()?.balance.orEmpty()
    val unallocatedCredit = balanceSnapshot.summary?.unallocatedCredits ?: "0"
    val document = pdf {
        metadata { title = "Statement of account — $customerName" }
        page(size = PageSize.A4) {
            padding = Padding.all(30.dp)
            column(spacing = 12.dp) {
                row(horizontalArrangement = HorizontalArrangement.SpaceBetween) {
                    column(spacing = 11.dp) {
                        row(spacing = 7.dp) {
                            card(background = StatementGreen, cornerRadius = 3.dp, padding = Padding.symmetric(horizontal = 8.dp, vertical = 4.dp)) {
                            text(company.companyName.take(1).uppercase()) { fontSize = 10.sp; bold = true; color = PdfColor.fromRgb(0xFFFFFF) }
                            }
                            text(company.companyName) { fontSize = 10.sp; bold = true; color = Ink }
                        }
                        text("STATEMENT OF") { fontSize = 27.sp; bold = true; color = StatementGreen }
                        text("ACCOUNT") { fontSize = 27.sp; bold = true; color = StatementGreen }
                    }
                    column(horizontalAlignment = HorizontalAlignment.End, spacing = 6.dp) {
                        row(spacing = 14.dp) {
                            text("STATEMENT NO.") { fontSize = 8.sp; color = MutedInk }
                            text("ST-${periodTo.filter(Char::isDigit).takeLast(4)}") { fontSize = 8.sp; bold = true; color = Ink }
                        }
                        row(spacing = 14.dp) {
                            text("AS OF") { fontSize = 8.sp; color = MutedInk }
                            text(periodTo) { fontSize = 8.sp; bold = true; color = Ink }
                        }
                        row(spacing = 14.dp) {
                            text("ACCOUNT") { fontSize = 8.sp; color = MutedInk }
                            text(customerName) { fontSize = 8.sp; bold = true; color = Ink }
                        }
                    }
                }
                divider(color = Rule, thickness = 0.6.dp)
                row(spacing = 24.dp) {
                    weighted(1f) { column(spacing = 4.dp) {
                        text("FROM") { fontSize = 8.sp; color = MutedInk }
                        text(company.companyName) { fontSize = 10.sp; bold = true; color = Ink }
                        company.address?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = Ink } }
                        company.phoneNumber?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = Ink } }
                        company.email?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = Ink } }
                    } }
                    weighted(1f) { column(spacing = 4.dp) {
                        text("ACCOUNT OF") { fontSize = 8.sp; color = MutedInk }
                        text(customerName) { fontSize = 10.sp; bold = true; color = Ink }
                        customerProfile.addressLine?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = Ink } }
                        customerProfile.city?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = Ink } }
                        customerProfile.email?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = Ink } }
                        customerProfile.phone?.takeIf(String::isNotBlank)?.let { text(it) { fontSize = 8.sp; color = Ink } }
                    } }
                }
                table(
                    columns = listOf(
                        TableColumn.Weight(1f), TableColumn.Fixed(58.dp), TableColumn.Fixed(72.dp),
                        TableColumn.Fixed(70.dp), TableColumn.Fixed(72.dp), TableColumn.Fixed(72.dp),
                    ),
                    border = TableBorder(color = Rule, width = 0.5.dp),
                    cellPadding = Padding.symmetric(horizontal = 6.dp, vertical = 7.dp),
                ) {
                    header {
                        cell("INVOICE") { fontSize = 7.sp; color = MutedInk }
                        cell("INVOICE DATE") { fontSize = 7.sp; color = MutedInk }
                        cell("DUE DATE") { fontSize = 7.sp; color = MutedInk }
                        cell("ORIGINAL", horizontalAlignment = HorizontalAlignment.End) { fontSize = 7.sp; color = MutedInk }
                        cell("PAID", horizontalAlignment = HorizontalAlignment.End) { fontSize = 7.sp; color = MutedInk }
                        cell("UNPAID", horizontalAlignment = HorizontalAlignment.End) { fontSize = 7.sp; color = MutedInk }
                    }
                    invoices.forEachIndexed { index, invoice ->
                        val paid = ((invoice.netTotal.toDoubleOrNull() ?: 0.0) - (invoice.amountDue.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)
                        row(background = if (index % 2 == 1) StatementStripe else PdfColor.fromRgb(0xFFFFFF)) {
                            cell(invoice.invoiceNumber ?: "—") { fontSize = 8.sp; color = Ink }
                            cell(invoice.issueDate?.takeLast(5) ?: "—") { fontSize = 8.sp; color = Ink }
                            cell(invoice.dueDate.takeLast(5)) { fontSize = 8.sp; color = Ink }
                            cell(money(invoice.total, invoice.currency), horizontalAlignment = HorizontalAlignment.End) { fontSize = 8.sp; color = Ink }
                            cell("${paid.format2()} ${invoice.currency}", horizontalAlignment = HorizontalAlignment.End) { fontSize = 8.sp; color = Ink }
                            cell(money(invoice.amountDue, invoice.currency), horizontalAlignment = HorizontalAlignment.End) { fontSize = 8.sp; color = Ink }
                        }
                    }
                    row {
                        cell("TOTAL UNPAID") { fontSize = 7.sp; bold = true; color = MutedInk }
                        cell("") {}
                        cell("") {}
                        cell("") {}
                        cell("") {}
                        cell(money(totalUnpaid, balanceSnapshot.accountingCurrency ?: first.accountingCurrency), horizontalAlignment = HorizontalAlignment.End) { fontSize = 8.sp; bold = true; color = Ink }
                    }
                }
                text("PAYMENT ACTIVITY") { fontSize = 8.sp; bold = true; color = MutedInk }
                table(
                    columns = listOf(TableColumn.Fixed(75.dp), TableColumn.Weight(1f), TableColumn.Fixed(100.dp)),
                    border = TableBorder(color = Rule, width = 0.5.dp),
                    cellPadding = Padding.symmetric(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    header {
                        cell("DATE") { fontSize = 7.sp; color = MutedInk }
                        cell("REFERENCE") { fontSize = 7.sp; color = MutedInk }
                        cell("PAID", horizontalAlignment = HorizontalAlignment.End) { fontSize = 7.sp; color = MutedInk }
                    }
                    paymentsInPeriod.forEachIndexed { index, payment ->
                        row(background = if (index % 2 == 1) StatementStripe else PdfColor.fromRgb(0xFFFFFF)) {
                            cell(payment.paidAt?.substringBefore('T') ?: "—") { fontSize = 8.sp; color = Ink }
                            cell(payment.reference?.takeIf(String::isNotBlank) ?: payment.paymentMethod ?: "Payment") { fontSize = 8.sp; color = Ink }
                            cell(money(payment.amount, payment.currency), horizontalAlignment = HorizontalAlignment.End) { fontSize = 8.sp; color = Ink }
                        }
                    }
                }
                spacer(height = 8.dp)
                row(spacing = 24.dp, horizontalArrangement = HorizontalArrangement.SpaceBetween) {
                    weighted(1f) { column(spacing = 6.dp) {
                        text("UNALLOCATED CREDIT") { fontSize = 7.sp; color = MutedInk }
                        text(money(unallocatedCredit, balanceSnapshot.accountingCurrency ?: first.accountingCurrency)) { fontSize = 9.sp; color = Ink }
                    } }
                    box(width = 225.dp) {
                        column(spacing = 9.dp) {
                            row(horizontalArrangement = HorizontalArrangement.SpaceBetween) {
                                text("TOTAL UNPAID") { fontSize = 7.sp; color = MutedInk }
                                text(money(totalUnpaid, balanceSnapshot.accountingCurrency ?: first.accountingCurrency)) { fontSize = 8.sp; bold = true; color = Ink }
                            }
                            row(horizontalArrangement = HorizontalArrangement.SpaceBetween) {
                                text("UNALLOCATED CREDIT") { fontSize = 7.sp; color = MutedInk }
                                text("−${money(unallocatedCredit, balanceSnapshot.accountingCurrency ?: first.accountingCurrency)}") { fontSize = 8.sp; color = Ink }
                            }
                            card(background = StatementGreen, cornerRadius = 3.dp, padding = Padding.all(14.dp)) {
                                column(spacing = 6.dp) {
                                    text("BALANCE DUE") { fontSize = 7.sp; color = PdfColor.fromRgb(0xB9D0C8) }
                                    text(money(closing, balanceSnapshot.accountingCurrency ?: first.accountingCurrency)) { fontSize = 20.sp; bold = true; color = PdfColor.fromRgb(0xFFFFFF) }
                                    divider(color = PdfColor.fromRgb(0x42665E), thickness = 0.5.dp)
                                    row(horizontalArrangement = HorizontalArrangement.SpaceBetween) {
                                        text("AS OF") { fontSize = 7.sp; color = PdfColor.fromRgb(0xB9D0C8) }
                                        text(periodTo) { fontSize = 8.sp; color = PdfColor.fromRgb(0xFFFFFF) }
                                    }
                                }
                            }
                        }
                    }
                }
                spacer(height = 12.dp)
                divider(color = Rule, thickness = 0.6.dp)
                row(spacing = 24.dp) {
                    weighted(1.5f) { column(spacing = 4.dp) { text("NOTES") { fontSize = 7.sp; bold = true; color = MutedInk }; text(company.invoiceFooter?.takeIf(String::isNotBlank) ?: "—") { fontSize = 8.sp; color = MutedInk } } }
                    weighted(1.2f) { column(spacing = 4.dp) { text("REMITTANCE · QUOTE") { fontSize = 7.sp; bold = true; color = MutedInk }; text(customerName) { fontSize = 8.sp; color = MutedInk } } }
                    weighted(1f) { column(spacing = 4.dp) { text("CONTACT") { fontSize = 7.sp; bold = true; color = MutedInk }; text(company.email ?: company.phoneNumber ?: "—") { fontSize = 8.sp; color = MutedInk } } }
                }
            }
        }
    }
    val title = "${label("Statement", "كشف حساب", isArabic)} ${first.customer?.name ?: customerId}"
    return GeneratedPdf(
        bytes = document.toByteArray(),
        title = title,
        fileName = "statement-${safeFilePart(customerName)}-$from-$to.pdf",
    )
}
