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

/** Creates a color when [color] is null; editing and archiving are offered to OWNER and ADMIN only. */
@Composable
fun ColorEditorDialog(color: ColorDto?, state: ColorsListState, viewModel: ColorsViewModel, close: () -> Unit) {
    var code by remember(color?.id) { mutableStateOf(color?.code.orEmpty()) }
    var name by remember(color?.id) { mutableStateOf(color?.name.orEmpty()) }
    var hex by remember(color?.id) { mutableStateOf(color?.hex.orEmpty()) }

    FormDialog(if (color == null) "Add color" else "Edit color", close, dismissEnabled = !state.saving) {
        Field("Color code", code, { code = it })
        Field("Color name", name, { name = it })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("Swatch · #RRGGBB (optional)", hex, { hex = it }, Modifier.weight(1f))
            ColorSwatch(hex.trim(), Modifier.size(28.dp))
        }
        ErrorText(state.formError)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        Action("Save color", {
            if (color == null) viewModel.create(code, name, hex, close) else viewModel.update(color.id, code, name, hex, close)
        }, enabled = !state.saving)
        if (color != null) {
            if (color.isActive) Action("Archive color", { viewModel.archive(color.id, close) }, primary = false, enabled = !state.saving)
            else Action("Restore color", { viewModel.restore(color.id, close) }, primary = false, enabled = !state.saving)
        }
    }
}

@Composable
fun ColorImportDialog(state: ColorsListState, viewModel: ColorsViewModel, close: () -> Unit) {
    var text by remember { mutableStateOf("") }

    FormDialog("Import colors", close, dismissEnabled = !state.saving) {
        Text(L("Paste JSON rows with code and name, or CSV with a code,name,hex header."), color = Muted)
        Field("Colors to import", text, { text = it }, single = false)
        ErrorText(state.formError)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.importResult?.let { result ->
            InfoRow("Created", result.created.toString())
            InfoRow("Already existing", result.existing.toString())
            if (result.duplicatesInFile.isNotEmpty()) {
                SectionLabel("Duplicates in file")
                DataTable(
                    listOf("Row", "Code", "Merged into row"),
                    result.duplicatesInFile.map { listOf(it.row.toString(), it.code, it.mergedIntoRow.toString()) },
                    onRow = null,
                )
            }
            SectionLabel("Results")
            DataTable(
                listOf("Code", "Name", "Status"),
                result.results.map { listOf(it.color.code, it.color.name, if (it.created) "Created" else "Already existing") },
                onRow = null,
                leading = { ColorSwatch(result.results[it].color.hex) },
            )
        }
        Action("Import", { viewModel.import(text) }, enabled = !state.saving && text.isNotBlank())
    }
}
