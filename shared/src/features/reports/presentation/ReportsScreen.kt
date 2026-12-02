package org.bayoumebytes.ledgerflow.features.reports.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
fun ReportsScreen(state: ReportsState, viewModel: ReportsViewModel) {
    val filters = rememberRecordListState()
    LaunchedEffect(Unit) {
        filters.from = state.from
        filters.to = state.to
        viewModel.ensureLoaded()
    }
    RecordListLayout(
        page = "Reports",
        subtitle = "A practical view of your business numbers.",
        filters = filters,
        panelContent = false,
        footerLabel = "Figures are retrieved from your company account.",
        filterBar = {
            Panel(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("From · YYYY-MM-DD", filters.from, { filters.from = it }, Modifier.weight(1f))
                    Field("To · YYYY-MM-DD", filters.to, { filters.to = it }, Modifier.weight(1f))
                }
                val valid = validDateRange(filters.from, filters.to)
                ErrorText(if (valid) null else "Enter a valid date range.")
                OutlinedButton(
                    onClick = { viewModel.applyRange(filters.from, filters.to) },
                    enabled = valid && !state.loading,
                ) { Text(L("Apply filters")) }
            }
        },
    ) {
        when {
            state.loading && state.report == null -> CircularProgressIndicator()
            state.error != null && state.report == null -> {
                ErrorText(state.error)
                TextButton(viewModel::retry) { Text(L("Retry")) }
            }
            state.report != null -> {
                if (state.error != null) ErrorText(state.error)
                Reports(state)
            }
        }
    }
}
