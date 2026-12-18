package org.bayoumebytes.ledgerflow.features.colors.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.colors.data.dto.ColorDto

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorsScreen(state: ColorsListState, viewModel: ColorsViewModel, role: String?) {
    val access = colorAccess(role)
    var creating by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ColorDto?>(null) }
    val filters = rememberRecordListState()

    RecordListLayout(
        page = "Colors",
        subtitle = "Color codes shared by all products.",
        filters = filters,
        filterBar = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SearchField(state.query, viewModel::search, "Search by code or name…", Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (access.canCreate) {
                        Action("Add color", { viewModel.closeForm(); creating = true })
                        Action("Import colors", { viewModel.closeForm(); importing = true }, primary = false)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(state.includeArchived, viewModel::showArchived)
                        Text(L("Include archived"))
                    }
                }
            }
        },
    ) {
        state.existing?.let { color ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L("Using existing color") + " ${color.code} – ${color.name}", Modifier.weight(1f))
                TextButton(viewModel::dismissNotice) { Text(L("Close")) }
            }
        }
        val result = state.result
        ErrorText(state.error)
        when {
            result == null && state.loading -> CircularProgressIndicator()
            result == null -> TextButton(viewModel::refresh) { Text(L("Retry")) }
            else -> {
                CountLabel(result.pagination.total.toInt(), "Colors")
                DataTable(
                    listOf("Code", "Name", "Swatch", "Status"),
                    result.data.map { listOf(it.code, it.name, it.hex ?: "—", if (it.isActive) "Active" else "Archived") },
                    onRow = if (access.canManage) { index -> viewModel.closeForm(); editing = result.data[index] } else null,
                    badges = setOf(3),
                    leading = { ColorSwatch(result.data[it].hex) },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(viewModel::previous, enabled = !state.loading && state.page > 1) { Text(L("Previous")) }
                    Text(L("Page") + " ${state.page} " + L("of") + " ${result.pagination.totalPages.coerceAtLeast(1)}")
                    TextButton(viewModel::next, enabled = !state.loading && result.pagination.hasNextPage) { Text(L("Next")) }
                }
            }
        }
    }

    if (creating) ColorEditorDialog(null, state, viewModel) { creating = false }
    editing?.let { color -> ColorEditorDialog(color, state, viewModel) { editing = null } }
    if (importing) ColorImportDialog(state, viewModel) { importing = false }
}
