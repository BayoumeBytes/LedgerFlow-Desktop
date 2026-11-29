package org.bayoumebytes.ledgerflow.features.statements.presentation.remote

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.FormDialog
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository

@Composable
fun CustomerStatementRoute(customerId: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(customerId, scope) {
        CustomerStatementPresenter(StatementRepository(ApiClient.httpClient, ApiConfig.BASE_URL), customerId, scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.retry() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    FormDialog("Account statement · كشف حساب", close) {
        StatementDateFilters(state, presenter::applyRange)
        CustomerStatementContent(state, presenter::previousPage, presenter::nextPage, presenter::retry)
    }
}
