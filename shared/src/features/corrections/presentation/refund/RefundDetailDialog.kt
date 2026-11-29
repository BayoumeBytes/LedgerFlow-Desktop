package org.bayoumebytes.ledgerflow.features.corrections.presentation.refund

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel

@Composable
fun RefundDetailDialog(id: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(id, scope) { RefundDetailPresenter(CorrectionRepository(ApiClient.httpClient, ApiConfig.BASE_URL), id, scope) }
    val state by presenter.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.load() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    FormDialog("Refund", close) {
        if (state.loading) CircularProgressIndicator()
        ErrorText(state.error)
        if (state.error != null) TextButton(presenter::load) { Text(L("Retry")) }
        state.refund?.let { refund ->
            Badge(refund.status)
            Text(refund.reference ?: refund.id, style = MaterialTheme.typography.titleLarge.merge(LtrRecordTextStyle))
            InfoRow("Amount", moneyOrMissing(refund.amount, refund.currency), true)
            InfoRow("Payment", refund.paymentId.detailValue())
            InfoRow("Date", refund.postedAt?.substringBefore('T').detailValue())
            InfoRow("Method", paymentMethodLabel(refund.paymentMethod))
            InfoRow("Reason", refund.reason.detailValue())
            InfoRow("Reference", refund.reference.detailValue())
            Text(L("Record money already returned to the customer. This does not send money."), color = Muted)
        }
    }
}
