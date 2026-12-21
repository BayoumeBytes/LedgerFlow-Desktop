package org.bayoumebytes.ledgerflow.features.products.presentation.selection

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductSelector(
    enabled: Boolean = true,
    label: String = "Add product",
    state: ProductPickerState,
    onOpen: () -> Unit,
    onSearch: (String) -> Unit,
    onSelect: (ProductListItemDto) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    /** Offered at the bottom of an empty result so a typed name can become a new item; null hides it (e.g. for MEMBER). */
    onCreate: ((String) -> Unit)? = null,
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
            label = { Text(L(label)) },
            placeholder = { Text(L("Search products")) },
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
            state.products.forEach { product ->
                key(product.id) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(product.name, style = RecordTextStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val contact = listOfNotNull(product.sku, product.unitPrice.display(product.currency)).filter { it.isNotBlank() }.joinToString(" · ")
                                if (contact.isNotEmpty()) Text(contact, style = LtrRecordTextStyle, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        onClick = {
                            onSelect(product)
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
                state.pagination?.hasNextPage == true -> DropdownMenuItem(
                    text = { Text(L("Load more products")) }, onClick = onLoadMore,
                )
                state.products.isEmpty() -> DropdownMenuItem(
                    text = { Text(L("No products found.")) }, onClick = {}, enabled = false,
                )
            }
            val typed = state.search.trim()
            if (onCreate != null && typed.isNotEmpty() && state.products.isEmpty() && !state.loading && state.error == null) {
                DropdownMenuItem(
                    text = { Text(L("Create new item") + ": '$typed'", style = RecordTextStyle, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onCreate(typed)
                        expanded = false
                    },
                )
            }
        }
    }
}
