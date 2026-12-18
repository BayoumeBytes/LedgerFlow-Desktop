package org.bayoumebytes.ledgerflow.features.company.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.company.data.dto.ColorCreatePermission

/** Settings panel for OWNER and ADMIN. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MembersScreen(viewModel: MembersViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.ensureLoaded() }

    Panel(Modifier.fillMaxWidth()) {
        SectionLabel("Members & permissions")
        ErrorText(state.error)
        ErrorText(state.saveError)
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        val result = state.result
        if (result == null) {
            if (state.error != null) TextButton(viewModel::retry) { Text(L("Retry")) }
        } else {
            result.data.forEach { member ->
                val toggle = colorCreateToggle(member)
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(member.fullName.ifBlank { member.username }, style = RecordTextStyle, fontWeight = FontWeight.Medium)
                    Text(member.email ?: member.username, style = LtrRecordTextStyle, color = Muted, fontSize = MaterialTheme.typography.bodyMedium.fontSize)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Badge(member.role)
                        member.permissions.forEach { Badge(it) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Switch(
                            toggle.checked,
                            { viewModel.setColorCreate(member, it) },
                            enabled = toggle.enabled && state.savingUserId == null,
                        )
                        Column {
                            Text(L("Can create colors"), fontSize = MaterialTheme.typography.bodyMedium.fontSize)
                            toggle.note?.let { Text(L(it), color = Muted, fontSize = MaterialTheme.typography.bodySmall.fontSize) }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(viewModel::previous, enabled = !state.loading && state.page > 1) { Text(L("Previous")) }
                Text(L("Page") + " ${state.page} " + L("of") + " ${result.pagination.totalPages.coerceAtLeast(1)}")
                TextButton(viewModel::next, enabled = !state.loading && result.pagination.hasNextPage) { Text(L("Next")) }
            }
        }
    }
}
