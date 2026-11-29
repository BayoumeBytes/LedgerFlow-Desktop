package org.bayoumebytes.ledgerflow.features.customers.presentation.selection

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.customerValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerSelector(
    enabled: Boolean = true,
    state: CustomerPickerState,
    onOpen: () -> Unit,
    onSearch: (String) -> Unit,
    onSelect: (CustomerDto) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            expanded = it && enabled
            if (it && enabled) onOpen()
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = state.input,
            enabled = enabled,
            onValueChange = {
                onSearch(it.take(255))
                expanded = true
            },
            label = { Text(L("Customer")) },
            placeholder = { Text(L("Search customers")) },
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
            state.customers.forEach { customer ->
                key(customer.id) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(customer.name.customerValue(), style = RecordTextStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val contact = listOfNotNull(customer.email, customer.phone).filter { it.isNotBlank() }.joinToString(" · ")
                                if (contact.isNotEmpty()) Text(contact, style = LtrRecordTextStyle, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        onClick = {
                            onSelect(customer)
                            expanded = false
                        },
                    )
                }
            }
            when {
                state.loading -> DropdownMenuItem(
                    text = { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) },
                    onClick = {}, enabled = false,
                )
                state.error != null -> {
                    DropdownMenuItem(text = { Text(L(state.error), color = MaterialTheme.colorScheme.error) }, onClick = {}, enabled = false)
                    DropdownMenuItem(text = { Text(L("Retry")) }, onClick = onRetry)
                }
                state.customers.isEmpty() -> DropdownMenuItem(
                    text = { Text(L("No customers found.")) }, onClick = {}, enabled = false,
                )
                state.pagination?.hasNextPage == true -> DropdownMenuItem(
                    text = { Text(L("Load more customers")) }, onClick = onLoadMore,
                )
            }
        }
    }
}
