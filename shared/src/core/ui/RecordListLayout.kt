package org.bayoumebytes.ledgerflow.core.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.*

@Composable
fun RecordListLayout(
    page: String,
    subtitle: String,
    filters: RecordListState,
    action: String = "",
    onAction: () -> Unit = {},
    actionEnabled: Boolean = true,
    options: List<String> = emptyList(),
    dates: Boolean = false,
    panelContent: Boolean = true,
    footerLabel: String = "Local demo · USD only · changes reset on restart",
    filterBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val compact = LocalCompact.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(if (compact) 18.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Heading(page, subtitle)
        }
        if (action.isNotEmpty())
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchField(filters.search, { filters.search = it }, modifier = Modifier.weight(1f))
                    if (!compact)
                        Action(
                            action,
                            onAction,
                            enabled = actionEnabled,
                        )
                }
                if (compact) Action(action, onAction)
            }
        if (filterBar != null) item { filterBar() }
        else if (options.isNotEmpty()) item {
            SelectField("Filter", options[filters.filter], options, { filters.filter = it },
                if (compact) Modifier.fillMaxWidth() else Modifier.width(190.dp))
        }
        if (dates)
            item {
                Panel {
                    Text(
                        L("Date range"),
                        fontSize = 11.sp,
                        color = Muted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Field("From · YYYY-MM-DD", filters.from, { filters.from = it }, Modifier.weight(1f))
                        Field("To · YYYY-MM-DD", filters.to, { filters.to = it }, Modifier.weight(1f))
                    }
                    ErrorText(
                        if (!DemoDate.valid(filters.from) || !DemoDate.valid(filters.to) || filters.from > filters.to)
                            "Enter a valid date range."
                        else null
                    )
                }
            }
        item { if (panelContent) Panel(Modifier.fillMaxWidth(), content = content) else Column(content = content) }

        item {
            Text(
                L(footerLabel),
                fontSize = 10.sp,
                color = Muted,
            )
        }
    }
}
