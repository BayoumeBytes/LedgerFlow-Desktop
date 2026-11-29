package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.creditReasonCodes
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.creditReasonLabels

@Composable
internal fun InvoiceCreditNotesSection(
    state: InvoiceCreditNotesState, showEmpty: Boolean,
    select: (String) -> Unit, retry: () -> Unit, previous: () -> Unit, next: () -> Unit,
) {
    val records = state.records?.data.orEmpty()
    if (!state.loading && state.error == null && records.isEmpty() && !showEmpty) return
    Panel(Modifier.fillMaxWidth()) {
        SectionLabel("Credit notes")
        Text(L("Draft credit notes do not reduce the invoice balance. Select a row for details."), color = Muted)
        when {
            state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error != null -> {
                ErrorText(state.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            else -> {
                DataTable(
                    listOf("Reference", "Date", "Status", "Amount", "Reason", "Stock return"),
                    records.map { note ->
                        val reasonIndex = note.reasonCode?.let { creditReasonCodes.indexOf(it) } ?: -1
                        val reasonLabel = if (reasonIndex >= 0) L(creditReasonLabels[reasonIndex]) else note.reasonCode.detailValue()
                        listOf(
                            note.creditNoteNumber ?: note.id,
                            note.postedAt?.substringBefore('T').detailValue(), note.status,
                            if (note.status == "ISSUED") invoiceCreditChange(note.amount, note.currency) else moneyOrMissing(note.amount, note.currency),
                            listOf(reasonLabel, note.reason.detailValue()).joinToString(" · "),
                            L(if (note.hasReturn) "Yes" else "No"),
                        )
                    },
                    { select(records[it].id) }, badges = setOf(2),
                )
                val pagination = state.records?.pagination
                if (state.page > 1 || pagination?.hasNextPage == true) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(previous, enabled = state.page > 1) { Text(L("Previous")) }
                        Text(L("Page") + " ${state.page} " + L("of") + " ${pagination?.totalPages?.coerceAtLeast(1) ?: 1}")
                        TextButton(next, enabled = pagination?.hasNextPage == true) { Text(L("Next")) }
                    }
                }
            }
        }
    }
}
