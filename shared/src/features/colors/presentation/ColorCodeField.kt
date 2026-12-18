package org.bayoumebytes.ledgerflow.features.colors.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.colors.data.ColorRepository
import org.bayoumebytes.ledgerflow.features.colors.data.dto.ColorDto

/** A color code input that lists saved colors and also accepts a new code. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorCodeField(
    label: String,
    value: String,
    onType: (String) -> Unit,
    onPick: (ColorDto) -> Unit,
    enabled: Boolean = true,
) {
    val repository = remember { ColorRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    var expanded by remember { mutableStateOf(false) }
    // Only typed text filters the list, so reopening after a pick shows every saved color again.
    var query by remember { mutableStateOf("") }
    var matches by remember { mutableStateOf<List<ColorDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(expanded, query) {
        if (!expanded) return@LaunchedEffect
        matches = null
        error = null
        if (query.isNotEmpty()) delay(300L)
        try {
            matches = repository.getColors(query, pageSize = 10).data
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.serverMessage("Could not load colors.")
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it && enabled },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                query = it
                expanded = true
                onType(it)
            },
            enabled = enabled,
            label = { Text(L(label)) },
            singleLine = true,
            textStyle = RecordTextStyle,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 340.dp),
        ) {
            val found = matches
            when {
                error != null -> DropdownMenuItem(
                    text = { Text(L(error.orEmpty()), color = MaterialTheme.colorScheme.error) }, onClick = {}, enabled = false,
                )
                found == null -> DropdownMenuItem(
                    text = { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }, onClick = {}, enabled = false,
                )
                found.isEmpty() -> DropdownMenuItem(
                    text = { Text(L("No saved color matches. A new code is saved automatically.")) }, onClick = {}, enabled = false,
                )
                else -> found.forEach { color ->
                    DropdownMenuItem(
                        text = { Text("${color.code} – ${color.name}", style = RecordTextStyle) },
                        leadingIcon = { ColorSwatch(color.hex) },
                        onClick = {
                            query = ""
                            expanded = false
                            onPick(color)
                        },
                    )
                }
            }
        }
    }
}
