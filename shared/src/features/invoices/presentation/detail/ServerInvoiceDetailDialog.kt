package org.example.ktckmp.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.ktckmp.app.L
import org.example.ktckmp.core.network.ApiClient
import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.invoices.data.InvoiceRepository
import org.example.ktckmp.features.invoices.presentation.invoiceLifecycleLabel
import org.example.ktckmp.features.invoices.presentation.invoicePaymentLabel

/** Fetch the detail contract independently from the list summary. */
@Composable
fun ServerInvoiceDetailDialog(invoiceId: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(invoiceId, scope) {
        InvoiceDetailPresenter(InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.load(invoiceId) }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    InvoiceDetailDialog(state, retry = { presenter.load(invoiceId) }, close = close)
}

@Composable
private fun InvoiceDetailDialog(state: InvoiceDetailState, retry: () -> Unit, close: () -> Unit) {
    FormDialog("Invoice", close) {
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                ErrorText(state.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            state.invoice != null -> {
                val invoice = state.invoice
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Badge(invoiceLifecycleLabel(invoice.status ?: "—"))
                    if (invoice.status == "ISSUED") Badge(invoicePaymentLabel(invoice.paymentStatus ?: "—"))
                    if (invoice.isOverdue) Badge("Overdue")
                }
                val document = invoice.toDocumentState()
                InvoiceDocument(document)
                InvoiceBalanceSummary(document)
            }
        }
    }
}
