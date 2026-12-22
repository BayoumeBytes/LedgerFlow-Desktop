package org.bayoumebytes.ledgerflow.features.printing

import com.conamobile.pdfkmp.pdf
import com.conamobile.pdfkmp.style.PdfColor
import com.conamobile.pdfkmp.style.PdfFont
import com.conamobile.pdfkmp.style.TableColumn
import com.conamobile.pdfkmp.style.TableBorder
import com.conamobile.pdfkmp.style.TextAlign
import com.conamobile.pdfkmp.style.TextStyle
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
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.descriptionWithColor
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentListItemDto
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository
import org.bayoumebytes.ledgerflow.resources.Res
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

private class Fonts(val regular: PdfFont, val bold: PdfFont)

@OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
private suspend fun loadFonts() = Fonts(
    regular = PdfFont.Custom(name = "NotoSansArabic", bytes = Res.readBytes("font/noto_sans_arabic_regular.ttf")),
    bold = PdfFont.Custom(name = "NotoSansArabic-Bold", bytes = Res.readBytes("font/noto_sans_arabic_bold.ttf")),
)

private fun ContainerScope.pairLine(label: String, value: String, isArabic: Boolean, textFont: PdfFont) {
    row(spacing = 12.dp) {
        weighted(1f) {
            text(if (isArabic) value else label) { font = textFont; fontSize = 10.sp }
        }
        weighted(1f) {
            text(if (isArabic) label else value) {
                font = textFont; fontSize = 10.sp
                if (!isArabic) align = TextAlign.End
            }
        }
    }
}

/** A label and its value at opposite edges; the label sits on the right in Arabic. */
private fun ContainerScope.statementLine(
    label: String,
    value: String,
    isArabic: Boolean,
    valueFont: PdfFont,
    labelColor: PdfColor = MutedInk,
    valueColor: PdfColor = Ink,
) {
    row(spacing = 8.dp) {
        weighted(1f) {
            text(if (isArabic) value else label) {
                fontSize = 8.sp
                color = if (isArabic) valueColor else labelColor
                if (isArabic) font = valueFont
            }
        }
        weighted(1f) {
            text(if (isArabic) label else value) {
                fontSize = 8.sp
                color = if (isArabic) labelColor else valueColor
                if (!isArabic) {
                    font = valueFont
                    align = TextAlign.End
                }
            }
        }
    }
}

private fun rightAlign(value: String): TextAlign =
    if (value.any { it in '\u0600'..'\u06FF' }) TextAlign.Start else TextAlign.End

/** Keeps a line on the left edge; `Start` and `End` swap sides for right-to-left text. */
private fun leftAlign(value: String): TextAlign =
    if (value.firstOrNull(Char::isLetter) in '\u0600'..'\u06FF') TextAlign.End else TextAlign.Start

/**
 * pdfkmp's Arabic shaper has no entry for alef maksura (ى), so it prints detached.
 * Farsi yeh (ی) looks the same at the end of a word and is shaped correctly.
 */
private fun String.printable(): String = replace('\u0649', '\u06CC')

fun Double.format2(): String {
    val cents = (this * 100).roundToLong()
    val sign = if (cents < 0) "-" else ""
    val absCents = abs(cents)
    return "$sign${absCents / 100}.${(absCents % 100).toString().padStart(2, '0')}"
}

private fun money(amount: String?, currency: String?): String =
    listOfNotNull(currency?.takeIf(String::isNotBlank), amount?.takeIf(String::isNotBlank)).joinToString(" ")
        .ifBlank { "—" }

private fun safeFilePart(value: String): String =
    value.map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '_' }.joinToString("")

private fun label(english: String, arabic: String, isArabic: Boolean): String =
    if (isArabic) arabic.printable() else english

private fun endAlignment(isArabic: Boolean): HorizontalAlignment =
    if (isArabic) HorizontalAlignment.Start else HorizontalAlignment.End

private fun spaceBetweenArrangement(isArabic: Boolean): HorizontalArrangement =
    HorizontalArrangement.SpaceBetween // Same for both

private fun endArrangement(isArabic: Boolean): HorizontalArrangement =
    if (isArabic) HorizontalArrangement.Start else HorizontalArrangement.End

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
            url.startsWith('/') -> ApiConfig.BASE_URL.substringBefore("/api/v1") + url
            else -> ApiConfig.BASE_URL.trimEnd('/') + "/" + url
        }
        client.get(resolvedUrl).body<ByteArray>()
    }
    val fonts = loadFonts()

    val document = pdf {
        defaultTextStyle = TextStyle.Default.copy(font = fonts.regular)
        defaultPageBreakStrategy = PageBreakStrategy.Slice
        metadata { title = "${label("Invoice", "فاتورة", isArabic)} ${invoice.invoiceNumber ?: invoice.id}" }
        page(size = PageSize.A4) {
            padding = Padding.symmetric(horizontal = 32.dp, vertical = 32.dp)
            column(spacing = 10.dp) {
                row(
                    spacing = 12.dp,
                    horizontalArrangement = spaceBetweenArrangement(isArabic),
                    verticalAlignment = VerticalAlignment.Center,
                ) {
                    weighted(1f) {
                        if (logoBytes != null) image(bytes = logoBytes, width = 112.dp, height = 64.dp)
                    }
                    weighted(1f) {
                        column(horizontalAlignment = endAlignment(isArabic)) {
                            text(label("INVOICE", "فاتورة", isArabic)) { fontSize = 16.sp; color = MutedInk }
                            text(invoice.company?.name.orEmpty().printable()) { fontSize = 10.sp; font = fonts.bold; color = Ink }
                            invoice.company?.address?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = MutedInk } }
                            invoice.company?.phone?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = MutedInk } }
                            invoice.company?.email?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = MutedInk } }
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
                            text(label("BILL TO", "إلى", isArabic)) {
                                fontSize = 10.sp; color = Ink; font = fonts.bold
                                align = leftAlign(label("BILL TO", "إلى", isArabic))
                            }
                            val name = (invoice.customer?.name ?: "—").printable()
                            text(name) { fontSize = 12.sp; color = Ink; align = leftAlign(name) }
                            listOfNotNull(invoice.customer?.address, invoice.customer?.phone, invoice.customer?.email)
                                .filter(String::isNotBlank)
                                .map { it.printable() }
                                .forEach { text(it) { fontSize = 9.sp; align = leftAlign(it) } }
                        }
                        cell {
                            pairLine(
                                label("Invoice #", "رقم الفاتورة", isArabic),
                                invoice.invoiceNumber ?: "—",
                                isArabic,
                                fonts.bold
                            )
                            pairLine(
                                label("Date", "التاريخ", isArabic),
                                invoice.dates?.issueDate ?: "—",
                                isArabic,
                                fonts.regular
                            )
                        }
                    }
                }

                val itemColumns = listOf(
                    TableColumn.Weight(5f),
                    TableColumn.Weight(1.5f),
                    TableColumn.Weight(2f),
                    TableColumn.Weight(2f),
                )
                table(
                    columns = if (isArabic) itemColumns.reversed() else itemColumns,
                    border = TableBorder.None,
                    cellPadding = Padding.symmetric(horizontal = 5.dp, vertical = 4.dp),
                ) {
                    header {
                        val cells = listOf<() -> Unit>(
                            { cell(label("Item", "الصنف", isArabic)) { font = fonts.bold; color = Ink } },
                            {
                                cell(
                                    label("Qty", "الكمية", isArabic),
                                    horizontalAlignment = endAlignment(isArabic)
                                ) { font = fonts.bold; color = Ink }
                            },
                            {
                                cell(
                                    label("Price", "السعر", isArabic),
                                    horizontalAlignment = endAlignment(isArabic)
                                ) { font = fonts.bold; color = Ink }
                            },
                            {
                                cell(
                                    label("Amount", "المبلغ", isArabic),
                                    horizontalAlignment = endAlignment(isArabic)
                                ) { font = fonts.bold; color = Ink }
                            },
                        )
                        (if (isArabic) cells.reversed() else cells).forEach { it() }
                    }
                    invoice.items.sortedBy { it.position ?: Int.MAX_VALUE }.forEach { item ->
                        row {
                            val description = (item.descriptionWithColor() ?: "—").printable()
                            val numbers = listOf(
                                item.quantity ?: "—",
                                money(item.unitPrice, invoice.currency),
                                money(item.amount ?: item.subtotal ?: item.total, invoice.currency),
                            )
                            val cells = listOf<() -> Unit>(
                                {
                                    cell {
                                        text(description) {
                                            font = fonts.bold; fontSize = 9.sp
                                            if (isArabic) align = rightAlign(description)
                                        }
                                        item.unit?.takeIf(String::isNotBlank)?.let { unit ->
                                            text(unit.printable()) {
                                                fontSize = 8.sp; color = MutedInk
                                                if (isArabic) align = rightAlign(unit)
                                            }
                                        }
                                    }
                                },
                            ) + numbers.map { value ->
                                {
                                    cell(value, horizontalAlignment = endAlignment(isArabic)) {
                                        fontSize = 9.sp
                                        if (isArabic) align = TextAlign.End
                                    }
                                }
                            }
                            (if (isArabic) cells.reversed() else cells).forEach { it() }
                        }
                    }
                }

                divider(color = Rule, thickness = 0.7.dp)
                row(horizontalArrangement = endArrangement(isArabic)) {
                    column {
                        fun totalLine(label: String, value: String, strong: Boolean = false) {
                            pairLine(label, value, isArabic, if (strong) fonts.bold else fonts.regular)
                        }
                        totalLine(
                            label("Subtotal", "الإجمالي الفرعي", isArabic),
                            money(invoice.totals.subtotal, invoice.currency)
                        )
                        invoice.totals.discount?.let {
                            totalLine(label("Discount", "الخصم", isArabic), money(it, invoice.currency))
                        }
                        invoice.totals.tax?.let {
                            totalLine(label("Tax", "الضريبة", isArabic), money(it, invoice.currency))
                        }
                        totalLine(
                            label("Total", "الإجمالي", isArabic),
                            money(invoice.totals.total, invoice.currency),
                            strong = true
                        )
                        if (allPayments.isNotEmpty()) {
                            allPayments.forEach { receipt ->
                                receipt.allocations.filter { it.invoiceId == invoice.id }.forEach { allocation ->
                                    totalLine(
                                        "${
                                            label(
                                                "Paid on",
                                                "مدفوع بتاريخ",
                                                isArabic
                                            )
                                        } ${receipt.paidAt?.substringBefore('T') ?: "—"}",
                                        money(allocation.invoiceAmount, allocation.invoiceCurrency)
                                    )
                                }
                            }
                        } else if (invoice.totals.paid != null) {
                            totalLine(label("Paid", "المدفوع", isArabic), money(invoice.totals.paid, invoice.currency))
                        }
                        spacer(height = 8.dp)
                        card(background = PaleBlue, cornerRadius = 0.dp, padding = Padding.all(12.dp)) {
                            column(horizontalAlignment = endAlignment(isArabic)) {
                                text(label("Amount Due", "المبلغ المستحق", isArabic)) {
                                    fontSize = 10.sp; color = PdfColor.fromRgb(0x000000)
                                    if (isArabic) align = TextAlign.End
                                }
                                text(money(invoice.totals.amountDue, invoice.currency)) {
                                    fontSize = 18.sp; color = Ink
                                }
                            }
                        }
                    }
                }
                invoice.company?.invoiceFooter?.takeIf(String::isNotBlank)?.let {
                    text(it.printable()) { fontSize = 9.sp; color = MutedInk }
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
    includeVoided: Boolean = false,
): GeneratedPdf {
    val first = repository.getStatement(customerId, from, to, page = 1, includeVoided = includeVoided)
    val cutoff = first.cutoff
    val entries = first.entries.toMutableList()
    var page = 1
    var pagination = first.pagination
    while (pagination?.hasNextPage == true) {
        coroutineContext.ensureActive()
        check(page < 100_000 && page < (pagination?.totalPages ?: 0)) { "Customer statement has too many pages." }
        check(!cutoff.isNullOrBlank()) { "The server did not return a statement cutoff for consistent pagination." }
        page++
        val next = repository.getStatement(customerId, from, to, page, cutoff, includeVoided)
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
        val result = repository.getCustomerInvoices(customerId, invoicePage, includeVoided)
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
    val fonts = loadFonts()   // add this
    val document = pdf {
        defaultTextStyle = TextStyle.Default.copy(font = fonts.regular)
        metadata { title = "${label("Statement", "كشف حساب", isArabic)} — $customerName" }
        page(size = PageSize.A4) {
            padding = Padding.all(30.dp)
            column(spacing = 12.dp) {
                fun ContainerScope.brand() {
                    row(spacing = 7.dp) {
                        card(
                            background = StatementGreen,
                            cornerRadius = 3.dp,
                            padding = Padding.symmetric(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            text(company.companyName.take(1).uppercase().printable()) {
                                fontSize = 10.sp; font = fonts.bold; color = PdfColor.fromRgb(0xFFFFFF)
                            }
                        }
                        text(company.companyName.printable()) { fontSize = 10.sp; font = fonts.bold; color = Ink }
                    }
                }
                fun ContainerScope.title(value: String) {
                    text(value) { fontSize = 27.sp; font = fonts.bold; color = StatementGreen }
                }
                fun ContainerScope.details() {
                    column(spacing = 6.dp) {
                        statementLine(
                            label("STATEMENT NO.", "رقم الكشف", isArabic),
                            "ST-${periodTo.filter(Char::isDigit).takeLast(4)}",
                            isArabic,
                            fonts.bold,
                        )
                        statementLine(label("AS OF", "كما في", isArabic), periodTo, isArabic, fonts.bold)
                        statementLine(
                            label("ACCOUNT", "الحساب", isArabic), customerName.printable(), isArabic, fonts.bold
                        )
                    }
                }
                row(spacing = 24.dp) {
                    weighted(1f) {
                        column(spacing = 11.dp) {
                            brand()
                            if (isArabic) {
                                details()
                            } else {
                                title("STATEMENT OF")
                                title("ACCOUNT")
                            }
                        }
                    }
                    weighted(1f) {
                        if (isArabic) title("كشف حساب".printable()) else details()
                    }
                }
                divider(color = Rule, thickness = 0.6.dp)
                row(spacing = 24.dp) {
                    weighted(1f) {
                        column(spacing = 4.dp) {
                            text(label("FROM", "من", isArabic)) { fontSize = 8.sp; color = MutedInk }
                            text(company.companyName.printable()) { fontSize = 10.sp; font = fonts.bold; color = Ink }
                            company.address?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = Ink } }
                            company.phoneNumber?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = Ink } }
                            company.email?.takeIf(String::isNotBlank)?.let { text(it.printable()) { fontSize = 8.sp; color = Ink } }
                        }
                    }
                    weighted(1f) {
                        column(spacing = 4.dp) {
                            text(label("ACCOUNT OF", "حساب", isArabic)) { fontSize = 8.sp; color = MutedInk }
                            text(customerName.printable()) { fontSize = 10.sp; font = fonts.bold; color = Ink }
                            customerProfile.addressLine?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = Ink } }
                            customerProfile.city?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = Ink } }
                            customerProfile.email?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = Ink } }
                            customerProfile.phone?.takeIf(String::isNotBlank)
                                ?.let { text(it.printable()) { fontSize = 8.sp; color = Ink } }
                        }
                    }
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
                        cell(label("INVOICE", "الفاتورة", isArabic)) { fontSize = 7.sp; color = MutedInk }
                        cell(label("INVOICE DATE", "تاريخ الفاتورة", isArabic)) { fontSize = 7.sp; color = MutedInk }
                        cell(label("DUE DATE", "تاريخ الاستحقاق", isArabic)) { fontSize = 7.sp; color = MutedInk }
                        cell(
                            label("ORIGINAL", "الأصل", isArabic),
                            horizontalAlignment = endAlignment(isArabic)
                        ) { fontSize = 7.sp; color = MutedInk }
                        cell(
                            label("PAID", "المدفوع", isArabic),
                            horizontalAlignment = endAlignment(isArabic)
                        ) { fontSize = 7.sp; color = MutedInk }
                        cell(
                            label("UNPAID", "غير مدفوع", isArabic),
                            horizontalAlignment = endAlignment(isArabic)
                        ) { fontSize = 7.sp; color = MutedInk }
                    }
                    invoices.forEachIndexed { index, invoice ->
                        val paid = ((invoice.netTotal.toDoubleOrNull() ?: 0.0) - (invoice.amountDue.toDoubleOrNull()
                            ?: 0.0)).coerceAtLeast(0.0)
                        row(background = if (index % 2 == 1) StatementStripe else PdfColor.fromRgb(0xFFFFFF)) {
                            val voided = invoice.status == "VOIDED"
                            val number = invoice.invoiceNumber ?: "—"
                            cell(if (voided) "$number · ${label("VOIDED", "ملغاة", isArabic).printable()}" else number) {
                                fontSize = 8.sp; color = Ink
                            }
                            cell(invoice.issueDate?.takeLast(5) ?: "—") { fontSize = 8.sp; color = Ink }
                            cell(invoice.dueDate.takeLast(5)) { fontSize = 8.sp; color = Ink }
                            cell(
                                money(invoice.total, invoice.currency),
                                horizontalAlignment = endAlignment(isArabic)
                            ) { fontSize = 8.sp; color = Ink }
                            cell(
                                if (voided) "—" else "${paid.format2()} ${invoice.currency}",
                                horizontalAlignment = endAlignment(isArabic)
                            ) { fontSize = 8.sp; color = Ink }
                            cell(
                                money(invoice.amountDue, invoice.currency),
                                horizontalAlignment = endAlignment(isArabic)
                            ) { fontSize = 8.sp; color = Ink }
                        }
                    }
                    row {
                        cell(label("TOTAL UNPAID", "إجمالي غير مدفوع", isArabic)) {
                            fontSize = 7.sp; font = fonts.bold; color = MutedInk
                        }
                        cell("") {}
                        cell("") {}
                        cell("") {}
                        cell("") {}
                        cell(
                            money(totalUnpaid, balanceSnapshot.accountingCurrency ?: first.accountingCurrency),
                            horizontalAlignment = endAlignment(isArabic)
                        ) { fontSize = 8.sp; font = fonts.bold; color = Ink }
                    }
                }
                text(label("PAYMENT ACTIVITY", "نشاط المدفوعات", isArabic)) {
                    fontSize = 8.sp; font = fonts.bold; color = MutedInk
                }
                table(
                    columns = listOf(TableColumn.Fixed(75.dp), TableColumn.Weight(1f), TableColumn.Fixed(100.dp)),
                    border = TableBorder(color = Rule, width = 0.5.dp),
                    cellPadding = Padding.symmetric(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    header {
                        cell(label("DATE", "التاريخ", isArabic)) { fontSize = 7.sp; color = MutedInk }
                        cell(label("REFERENCE", "المرجع", isArabic)) { fontSize = 7.sp; color = MutedInk }
                        cell(
                            label("PAID", "المدفوع", isArabic),
                            horizontalAlignment = endAlignment(isArabic)
                        ) { fontSize = 7.sp; color = MutedInk }
                    }
                    paymentsInPeriod.forEachIndexed { index, payment ->
                        row(background = if (index % 2 == 1) StatementStripe else PdfColor.fromRgb(0xFFFFFF)) {
                            cell(payment.paidAt?.substringBefore('T') ?: "—") { fontSize = 8.sp; color = Ink }
                            cell(
                                (payment.reference?.takeIf(String::isNotBlank)
                                    ?.let { if (it == "Advance payment") label(it, "دفعة مقدمة", isArabic) else it }
                                    ?: payment.paymentMethod ?: label("Payment", "دفعة", isArabic)).printable()
                            ) { fontSize = 8.sp; color = Ink }
                            cell(
                                money(payment.amount, payment.currency),
                                horizontalAlignment = endAlignment(isArabic)
                            ) { fontSize = 8.sp; color = Ink }
                        }
                    }
                }
                spacer(height = 8.dp)
                row(spacing = 24.dp, horizontalArrangement = spaceBetweenArrangement(isArabic)) {
                    weighted(1f) {
                        column(spacing = 6.dp) {
                            val creditLabel = label("UNALLOCATED CREDIT", "رصيد غير مخصص", isArabic)
                            text(creditLabel) {
                                fontSize = 7.sp; color = MutedInk; align = leftAlign(creditLabel)
                            }
                            text(
                                money(
                                    unallocatedCredit,
                                    balanceSnapshot.accountingCurrency ?: first.accountingCurrency
                                )
                            ) { fontSize = 9.sp; color = Ink }
                        }
                    }
                    box(width = 225.dp) {
                        column(spacing = 9.dp) {
                            statementLine(
                                label("TOTAL UNPAID", "إجمالي غير مدفوع", isArabic),
                                money(totalUnpaid, balanceSnapshot.accountingCurrency ?: first.accountingCurrency),
                                isArabic,
                                fonts.bold,
                            )
                            statementLine(
                                label("UNALLOCATED CREDIT", "رصيد غير مخصص", isArabic),
                                "−${money(unallocatedCredit, balanceSnapshot.accountingCurrency ?: first.accountingCurrency)}",
                                isArabic,
                                fonts.regular,
                            )
                            card(background = StatementGreen, cornerRadius = 3.dp, padding = Padding.all(14.dp)) {
                                column(spacing = 6.dp) {
                                    text(label("BALANCE DUE", "الرصيد المستحق", isArabic)) {
                                        fontSize = 7.sp; color = PdfColor.fromRgb(0xB9D0C8)
                                    }
                                    text(
                                        money(
                                            closing,
                                            balanceSnapshot.accountingCurrency ?: first.accountingCurrency
                                        )
                                    ) { fontSize = 20.sp; font = fonts.bold; color = PdfColor.fromRgb(0xFFFFFF) }
                                    divider(color = PdfColor.fromRgb(0x42665E), thickness = 0.5.dp)
                                    statementLine(
                                        label("AS OF", "كما في", isArabic),
                                        periodTo,
                                        isArabic,
                                        fonts.regular,
                                        labelColor = PdfColor.fromRgb(0xB9D0C8),
                                        valueColor = PdfColor.fromRgb(0xFFFFFF),
                                    )
                                }
                            }
                        }
                    }
                }
                spacer(height = 12.dp)
                divider(color = Rule, thickness = 0.6.dp)
                row(spacing = 24.dp) {
                    weighted(1.5f) {
                        column(spacing = 4.dp) {
                            text(label("NOTES", "ملاحظات", isArabic)) {
                                fontSize = 7.sp; font = fonts.bold; color = MutedInk
                            }; text((company.invoiceFooter?.takeIf(String::isNotBlank) ?: "—").printable()) {
                            fontSize = 8.sp; color = MutedInk
                        }
                        }
                    }
                    weighted(1.2f) {
                        column(spacing = 4.dp) {
                            text(
                                label(
                                    "REMITTANCE · QUOTE",
                                    "تسوية · عرض سعر",
                                    isArabic
                                )
                            ) { fontSize = 7.sp; font = fonts.bold; color = MutedInk }; text(customerName.printable()) {
                            fontSize = 8.sp; color = MutedInk
                        }
                        }
                    }
                    weighted(1f) {
                        column(spacing = 4.dp) {
                            text(label("CONTACT", "اتصال", isArabic)) {
                                fontSize = 7.sp; font = fonts.bold; color = MutedInk
                            }; text((company.email ?: company.phoneNumber ?: "—").printable()) { fontSize = 8.sp; color = MutedInk }
                        }
                    }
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
