package org.bayoumebytes.ledgerflow.features.products.presentation.variants

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
fun AddVariantsDialog(state: VariantsState, presenter: VariantsPresenter, onChanged: () -> Unit, close: () -> Unit) {
    FormDialog("Add variants", close, dismissEnabled = !state.saving) {
        state.rows.forEachIndexed { index, row ->
            Panel(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field("Color code", row.colorCode, { presenter.updateRow(index, row.copy(colorId = null, colorCode = it)) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton({ presenter.pickColor(index) }, enabled = !state.saving) { Text(L("Pick from library")) }
                        if (state.rows.size > 1) TextButton({ presenter.removeRow(index) }, enabled = !state.saving) { Text(L("Remove row")) }
                    }
                    if (state.pickingRow == index) {
                        SearchField(state.colorQuery, presenter::searchColors, "Search by code or name…", Modifier.fillMaxWidth())
                        ErrorText(state.colorError)
                        state.colorMatches.forEach { color ->
                            Row(
                                Modifier.fillMaxWidth().clickable { presenter.chooseColor(color) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ColorSwatch(color.hex)
                                Text("${color.code} – ${color.name}", style = RecordTextStyle)
                            }
                        }
                    }
                    if (row.colorId == null) Field("Color name (optional)", row.colorName, { presenter.updateRow(index, row.copy(colorName = it)) })
                    else Text(row.colorName, color = Muted, style = RecordTextStyle)
                    Field("Price (optional)", row.unitPrice, { presenter.updateRow(index, row.copy(unitPrice = it)) })
                    Field("Cost (optional)", row.costPrice, { presenter.updateRow(index, row.copy(costPrice = it)) })
                    Field("Opening quantity (optional)", row.openingQuantity, { presenter.updateRow(index, row.copy(openingQuantity = it)) })
                }
            }
        }
        TextButton(presenter::addRow, enabled = !state.saving) { Text(L("Add another row")) }
        ErrorText(state.formError)
        if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.bulkResult?.let { result ->
            InfoRow("Variants created", result.created.toString())
            if (result.duplicates.isNotEmpty()) {
                SectionLabel("Already on this product")
                DataTable(
                    listOf("Row", "Code", "Status"),
                    result.duplicates.map { listOf(it.row.toString(), it.code, if (it.isActive) "Active" else "Archived") },
                    onRow = null,
                )
            }
            if (result.duplicatesInRequest.isNotEmpty()) {
                SectionLabel("Duplicate rows merged")
                DataTable(
                    listOf("Row", "Code", "Merged into row"),
                    result.duplicatesInRequest.map { listOf(it.row.toString(), it.code, it.mergedIntoRow.toString()) },
                    onRow = null,
                )
            }
        }
        Action("Save variants", { presenter.submit(onChanged) }, enabled = !state.saving)
    }
}
