package org.bayoumebytes.ledgerflow.features.products.presentation.variants

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VariantsTab(state: VariantsState, presenter: VariantsPresenter, currency: String, canEdit: Boolean, onChanged: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(presenter) { presenter.load() }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canEdit) Action("Add variants", { presenter.startAdding(); adding = true })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(state.includeArchived, presenter::showArchived)
            Text(L("Include archived"))
        }
    }
    ErrorText(state.error)
    ErrorText(state.actionError)
    if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    val result = state.result
    if (result == null) {
        if (state.error != null) TextButton({ presenter.load() }) { Text(L("Retry")) }
    } else {
        DataTable(
            listOf("Code", "Name", "Price", "Stock", "Status"),
            result.data.map {
                listOf(it.color.code, it.color.name, it.unitPrice.display(currency), it.quantity.toString(), if (it.isActive) "Active" else "Archived")
            },
            onRow = { selectedId = result.data[it].id },
            badges = setOf(4),
            leading = { ColorSwatch(result.data[it].color.hex) },
        )
        result.data.find { it.id == selectedId }?.let { variant ->
            SectionLabel("Selected variant")
            InfoRow("Color", "${variant.color.code} – ${variant.color.name}")
            InfoRow("Cost", variant.costPrice?.display(currency) ?: MissingFieldValue)
            InfoRow("Low-stock threshold", variant.lowStockThreshold?.toString() ?: MissingFieldValue)
            if (canEdit) {
                if (variant.isActive) Action("Archive variant", { presenter.setActive(variant, false, onChanged) }, primary = false, enabled = !state.saving)
                else Action("Restore variant", { presenter.setActive(variant, true, onChanged) }, primary = false, enabled = !state.saving)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton({ presenter.load(state.page - 1) }, enabled = !state.loading && state.page > 1) { Text(L("Previous")) }
            Text(L("Page") + " ${state.page} " + L("of") + " ${result.pagination.totalPages.coerceAtLeast(1)}")
            TextButton({ presenter.load(state.page + 1) }, enabled = !state.loading && result.pagination.hasNextPage) { Text(L("Next")) }
        }
    }
    if (adding) AddVariantsDialog(state, presenter, onChanged) { adding = false }
}
