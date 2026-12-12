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

data class GeneratedPdf(val bytes: ByteArray, val title: String, val fileName: String)

private val Ink = PdfColor.fromRgb(0x24364B)
private val MutedInk = PdfColor.fromRgb(0x65758B)
private val PaleBlue = PdfColor.fromRgb(0xEDF3F8)
private val Rule = PdfColor.fromRgb(0xD9DEE3)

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

    val document = pdf {
        defaultPageBreakStrategy = PageBreakStrategy.Slice
        metadata { title = "${label("Customer statement", "كشف حساب العميل", isArabic)} ${first.customer?.name ?: customerId}" }
        page {
            column {
                text(label("CUSTOMER STATEMENT", "كشف حساب العميل", isArabic)) { fontSize = 22.sp; bold = true; color = Ink }
                text(first.customer?.name ?: "—") { fontSize = 16.sp; bold = true; color = Ink }
                text("${label("Period", "الفترة", isArabic)}: ${first.period?.from ?: from} – ${first.period?.to ?: to}  ·  ${first.period?.timezone ?: "UTC"}") {
                    fontSize = 10.sp; color = MutedInk
                }
                text("${label("Opening balance", "الرصيد الافتتاحي", isArabic)}  ${money(first.summary?.openingBalance, first.accountingCurrency)}") { fontSize = 11.sp }
                text("${label("Total debits", "إجمالي المدين", isArabic)}  ${money(first.summary?.totalDebits, first.accountingCurrency)}") { fontSize = 11.sp }
                text("${label("Total credits", "إجمالي الدائن", isArabic)}  ${money(first.summary?.totalCredits, first.accountingCurrency)}") { fontSize = 11.sp }
                text(label("DATE  ·  REFERENCE / TYPE  ·  DEBIT  ·  CREDIT  ·  BALANCE", "التاريخ  ·  المرجع / النوع  ·  المدين  ·  الدائن  ·  الرصيد", isArabic)) { fontSize = 9.sp; bold = true; color = Ink }
                entries.forEach { entry ->
                    text("${entry.date ?: entry.effectiveAt?.substringBefore('T') ?: "—"}  ·  ${entry.reference?.takeIf(String::isNotBlank) ?: entry.description ?: entry.sourceType ?: entry.type ?: "—"}  ·  ${money(entry.debit, first.accountingCurrency)}  ·  ${money(entry.credit, first.accountingCurrency)}  ·  ${money(entry.balance, first.accountingCurrency)}") {
                        fontSize = 9.sp
                    }
                }
                text("${label("Closing balance", "الرصيد الختامي", isArabic)}  ${money(first.summary?.closingBalance, first.accountingCurrency)}") {
                    fontSize = 15.sp; bold = true; color = Ink
                }
            }
        }
    }
    val title = "${label("Statement", "كشف حساب", isArabic)} ${first.customer?.name ?: customerId}"
    return GeneratedPdf(
        bytes = document.toByteArray(),
        title = title,
        fileName = "statement-${safeFilePart(customerId)}-$from-$to.pdf",
    )
}
