package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentPageDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentStatusLabel

@Composable
internal fun InvoicePaymentsSection(invoiceId: String) {
    val repository = remember { PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    var page by remember(invoiceId) { mutableIntStateOf(1) }
    var retry by remember(invoiceId) { mutableIntStateOf(0) }
    var result by remember(invoiceId) { mutableStateOf<PaymentPageDto?>(null) }
    var error by remember(invoiceId) { mutableStateOf(false) }

    LaunchedEffect(invoiceId, page, retry) {
        result = null
        error = false
        try {
            val payments = repository.invoicePayments(invoiceId, page)
            ensureActive()
            if (page > 1 && payments.pagination.totalPages < page) {
                page = payments.pagination.totalPages.coerceAtLeast(1)
            } else {
                result = payments
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = true
        }
    }

    Panel(Modifier.fillMaxWidth()) {
        SectionLabel("Payment history")
        val payments = result
        when {
            error -> {
                ErrorText("Could not load invoice payments.")
                TextButton({ retry++ }) { Text(L("Retry")) }
            }
            payments == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            payments.data.isEmpty() -> Text(L("No payments recorded for this invoice."), color = Muted)
            else -> {
                DataTable(
                    listOf("Date", "Received in", "Applied to invoice", "Status"),
                    payments.data.flatMap { payment ->
                        val date = payment.paidAt?.substringBefore('T').detailValue()
                        val status = paymentStatusLabel(payment.status)
                        val allocations = payment.allocations.filter { it.invoiceId == invoiceId }
                        if (allocations.isEmpty()) {
                            listOf(listOf(date, moneyOrMissing(payment.amount, payment.currency), "—", status))
                        } else {
                            allocations.map { allocation ->
                                listOf(
                                    date,
                                    moneyOrMissing(allocation.paymentAmount, payment.currency),
                                    moneyOrMissing(allocation.invoiceAmount, allocation.invoiceCurrency),
                                    status,
                                )
                            }
                        }
                    },
                    null, badges = setOf(3),
                )
            }
        }
        val pagination = payments?.pagination
        if (pagination != null && (page > 1 || pagination.hasNextPage)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ page-- }, enabled = page > 1) { Text(L("Previous")) }
                Text(L("Page") + " $page " + L("of") + " ${pagination.totalPages.coerceAtLeast(1)}")
                TextButton({ page++ }, enabled = pagination.hasNextPage && page < 100_000) { Text(L("Next")) }
            }
        }
    }
}
