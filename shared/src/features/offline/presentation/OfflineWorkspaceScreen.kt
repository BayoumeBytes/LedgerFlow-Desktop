package org.bayoumebytes.ledgerflow.features.offline.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.offline.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
fun OfflineWorkspaceScreen(onChanged: () -> Unit) {
    val connection by OfflineServices.runtime.state.collectAsStateWithLifecycle()
    val scope = connection.scope
    if (scope == null) { Text(L("No active company. Company synchronization is paused.")); return }
    key(scope) {
        val coroutineScope = rememberCoroutineScope()
        val presenter = remember(scope) { OfflineWorkspacePresenter(OfflineServices.database, OfflineServices.runtime, OfflineServices.journal, ApiClient.httpClient, scope, coroutineScope) }
        val state by presenter.state.collectAsStateWithLifecycle()
        val revision by OfflineServices.database.revision.collectAsStateWithLifecycle()
        var draftPage by remember { mutableStateOf(0) }
        var operationPage by remember { mutableStateOf(0) }
        var editing by remember { mutableStateOf(false) }
        var selected by remember { mutableStateOf<LocalInvoiceDraft?>(null) }
        var operationDetail by remember { mutableStateOf<PendingOperation?>(null) }
        LaunchedEffect(presenter, revision) { presenter.load() }
        LaunchedEffect(state.drafts.size, state.operations.size) {
            draftPage = draftPage.coerceAtMost(((state.drafts.size - 1) / 25).coerceAtLeast(0))
            operationPage = operationPage.coerceAtMost(((state.operations.size - 1) / 25).coerceAtLeast(0))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Heading("Offline workspace", "Local drafts have no official invoice number. Financial posting requires a verified server session.")
            Action("New local draft", { selected = null; editing = true }, enabled = !state.busy)
            ErrorText(state.error)
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            SectionLabel("Local invoice drafts")
            if (state.drafts.isEmpty()) Text(L("No local drafts."), color = Muted)
            state.drafts.drop(draftPage * 25).take(25).forEach { draft -> key(draft.id) { Panel(Modifier.fillMaxWidth()) {
                Badge("LOCAL DRAFT")
                Text(draft.updatedAt, style = LtrRecordTextStyle)
                val pending = state.operations.find { it.id == draft.publicationKey }
                val editable = pending == null || pending.status == OperationStatus.REJECTED
                if (editable) TextButton({ selected = draft; editing = true }, enabled = !state.busy) { Text(L("Edit")) }
                Button({ presenter.publish(draft, onChanged) }, enabled = connection.validated && connection.role != "VIEWER" && !state.busy && pending?.status !in listOf(OperationStatus.REVIEW, OperationStatus.REJECTED)) { Text(L("Publish server draft")) }
                if (editable) TextButton({ presenter.delete(draft) }, enabled = !state.busy) { Text(L("Delete local draft")) }
                else Text(L("Publication is pending or confirmed. Review its operation before changing this draft."), color = Muted)
            } } }
            OfflinePageControls(draftPage, state.drafts.size) { draftPage = it }
            SectionLabel("Pending operations")
            Text(L("Retries preserve the original key and request. Version conflicts require review."), color = Muted)
            if (state.operations.isEmpty()) Text(L("No pending operations."), color = Muted)
            state.operations.drop(operationPage * 25).take(25).forEach { operation -> key(operation.id) { Panel(Modifier.fillMaxWidth()) {
                Badge(operation.status.name)
                Text("${operation.method} ${operation.path}", style = LtrRecordTextStyle)
                TextButton({ operationDetail = operation }) { Text(L("Details")) }
                if (operation.status == OperationStatus.PENDING && operation.idempotencyKey != null || operation.status == OperationStatus.READY)
                    TextButton({ presenter.retry(operation, onChanged) }, enabled = !state.busy && connection.validated && connection.role != "VIEWER") { Text(L(if (operation.status == OperationStatus.READY) "Retry reviewed request" else "Retry original request")) }
                if (operation.status in listOf(OperationStatus.REVIEW, OperationStatus.PENDING, OperationStatus.READY) && operation.method in listOf("PATCH", "DELETE"))
                    TextButton({ presenter.reconcile(operation) }, enabled = !state.busy && connection.validated) { Text(L("Read current server state")) }
            } } }
            OfflinePageControls(operationPage, state.operations.size) { operationPage = it }
        }
        if (editing) LocalInvoiceDraftDialog(selected, close = { editing = false }, save = { body -> presenter.save(selected?.id, body) { editing = false } })
        operationDetail?.let { old ->
            val operation = state.operations.find { it.id == old.id } ?: old
            FormDialog("Operation details", { operationDetail = null }) {
                Badge(operation.status.name)
                Text(operation.path, style = LtrRecordTextStyle)
                SectionLabel("Original request")
                Text(operation.body.ifBlank { "—" }, style = LtrRecordTextStyle)
                SectionLabel("Server response")
                Text(operation.review ?: operation.response ?: "—", style = LtrRecordTextStyle)
            }
        }
    }
}

@Composable
private fun OfflinePageControls(page: Int, total: Int, change: (Int) -> Unit) {
    if (total <= 25) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton({ change(page - 1) }, enabled = page > 0) { Text(L("Previous")) }
        Text(L("Page") + " ${page + 1} " + L("of") + " ${(total + 24) / 25}")
        TextButton({ change(page + 1) }, enabled = (page + 1) * 25 < total) { Text(L("Next")) }
    }
}
