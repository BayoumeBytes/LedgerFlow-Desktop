package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import org.bayoumebytes.ledgerflow.features.invoices.data.dto.descriptionWithColor
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.quantityFromUnits
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.quantityUnits
import org.bayoumebytes.ledgerflow.features.invoices.data.CATALOG_PRICE_HINT
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.printing.GeneratedPdf
import org.bayoumebytes.ledgerflow.features.printing.PdfPreviewDialog
import org.bayoumebytes.ledgerflow.features.printing.buildInvoicePdf
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote.CreditNoteDetailDialog
import org.bayoumebytes.ledgerflow.features.invoices.presentation.invoicePaymentLabel
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.PayableInvoice
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.PaymentRecordDialog
import org.bayoumebytes.ledgerflow.app.LocalArabic

/** Opens [invoiceId] and follows revisions from there: a saved revision or a revision link replaces the shown invoice. */
@Composable
fun ServerInvoiceDetailDialog(invoiceId: String, close: () -> Unit, onVoided: () -> Unit = {}, onIssued: () -> Unit = {}, onCreditChanged: () -> Unit = {}, onDraftChanged: (Boolean) -> Unit = {}, onPaymentSaved: () -> Unit = {}, onRevised: () -> Unit = {}) {
    var shownId by remember(invoiceId) { mutableStateOf(invoiceId) }
    // Each invoice gets its own presenters and state, so nothing from the previous one can be shown or submitted.
    key(shownId) {
        InvoiceDetailSession(shownId, close, onVoided, onIssued, onCreditChanged, onDraftChanged, onPaymentSaved, onRevised, openInvoice = { shownId = it })
    }
}

/** Fetch the detail contract independently from the list summary. */
@Composable
private fun InvoiceDetailSession(invoiceId: String, close: () -> Unit, onVoided: () -> Unit, onIssued: () -> Unit, onCreditChanged: () -> Unit, onDraftChanged: (Boolean) -> Unit, onPaymentSaved: () -> Unit, onRevised: () -> Unit, openInvoice: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(invoiceId, scope) {
        InvoiceDetailPresenter(
            InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            scope,
        )
    }
    val history = remember(invoiceId, scope) {
        InvoiceCreditNotesPresenter(CorrectionRepository(ApiClient.httpClient, ApiConfig.BASE_URL), invoiceId, scope)
    }
    val printPayments = remember { PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    val isArabic = LocalArabic.current
    val state by presenter.state.collectAsStateWithLifecycle()
    val historyState by history.state.collectAsStateWithLifecycle()
    LaunchedEffect(history) { history.load() }
    DisposableEffect(history) { onDispose { history.cancel() } }
    var selectedCreditNote by remember(invoiceId) { mutableStateOf<String?>(null) }
    LaunchedEffect(presenter) { presenter.load(invoiceId) }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    var draftAction by remember(invoiceId) { mutableStateOf<String?>(null) }
    var creditOpen by remember(invoiceId) { mutableStateOf(false) }
    var paymentOpen by remember(invoiceId) { mutableStateOf(false) }
    var reviseOpen by remember(invoiceId) { mutableStateOf(false) }
    var reviseNotice by remember(invoiceId) { mutableStateOf<String?>(null) }
    var printLoading by remember(invoiceId) { mutableStateOf(false) }
    var printError by remember(invoiceId) { mutableStateOf<String?>(null) }
    var previewPdf by remember(invoiceId) { mutableStateOf<GeneratedPdf?>(null) }
    val invoice = state.invoice
    val payableInvoice = invoice?.let { PayableInvoice.from(it) }
    val customerId = invoice?.customer?.id
    if (paymentOpen && payableInvoice != null && customerId != null) {
        PaymentRecordDialog(
            initialCustomer = CustomerDto(customerId, name = invoice.customer.name),
            initialInvoice = payableInvoice,
            close = { paymentOpen = false },
            onSaved = { paymentOpen = false; presenter.load(invoiceId); onPaymentSaved() },
        )
        return
    }
    val selectedNoteId = selectedCreditNote
    if (selectedNoteId != null) {
        CreditNoteDetailDialog(
            id = selectedNoteId, close = { selectedCreditNote = null },
            onChanged = { presenter.load(invoiceId); history.load(); onCreditChanged() },
        )
        return
    }
    if (draftAction != null && invoice != null && invoice.status == "DRAFT") {
        org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.ServerInvoiceDraftDialog(invoice, deleting = draftAction == "delete",
            close = { draftAction = null }, onSaved = { deleted ->
                draftAction = null
                if (!deleted) presenter.load(invoiceId)
                onDraftChanged(deleted)
            })
        return
    }
    if (creditOpen && invoice != null) {
        org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote.CreditNoteEditorDialog(
            initialInvoice = invoice, close = { creditOpen = false },
            onSaved = { creditOpen = false; presenter.load(invoiceId); history.load(); onCreditChanged() },
        )
        return
    }
    if (reviseOpen && invoice != null) {
        org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.InvoiceRevisionDialog(
            invoice, close = { reviseOpen = false },
            onRevised = { newId -> onRevised(); openInvoice(newId) },
            onConflict = { message -> reviseOpen = false; reviseNotice = message; presenter.load(invoiceId); history.load() },
        )
        return
    }
    previewPdf?.let { document ->
        PdfPreviewDialog(document) { previewPdf = null }
        return
    }
    InvoiceDetailDialog(
        recordPayment = { paymentOpen = true }.takeIf { payableInvoice != null && customerId != null && invoice.replacedBy == null },
        revise = { reviseNotice = null; reviseOpen = true }, reviseNotice = reviseNotice, openInvoice = openInvoice,
        editDraft = { draftAction = "edit" }, deleteDraft = { draftAction = "delete" },
        beginIssue = presenter::beginIssue, cancelIssue = presenter::cancelIssue,
        confirmIssue = { presenter.confirmIssue { history.load(); onIssued() } }, createCredit = { creditOpen = true },
        retryBalanceApplication = presenter::retryBalanceApplication,
        creditNotes = historyState, selectCreditNote = { selectedCreditNote = it },
        creditedQuantities = historyState.creditedQuantities,
        quantityHistoryLoading = historyState.quantityLoading,
        quantityHistoryError = historyState.quantityError,
        retryCreditNotes = history::retry, previousCreditNotes = history::previous, nextCreditNotes = history::next,
        state = state, retry = { presenter.load(invoiceId) }, close = close,
        printInvoice = {
            val current = state.invoice ?: return@InvoiceDetailDialog
            if (!printLoading) scope.launch {
                printLoading = true
                printError = null
                try {
                    previewPdf = buildInvoicePdf(current, printPayments, ApiClient.httpClient, isArabic)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    printError = "Could not prepare or print the invoice."
                } finally {
                    printLoading = false
                }
            }
        }, printLoading = printLoading, printError = printError,
        beginVoid = presenter::beginVoid, changeReason = presenter::changeReason,
        cancelVoid = presenter::cancelVoid, confirmVoid = { presenter.confirmVoid { history.load(); onVoided() } },
    )
}

@Composable
private fun InvoiceDetailDialog(
    recordPayment: (() -> Unit)?,
    revise: () -> Unit, reviseNotice: String?, openInvoice: (String) -> Unit,
    editDraft: () -> Unit, deleteDraft: () -> Unit,
    beginIssue: () -> Unit, cancelIssue: () -> Unit, confirmIssue: () -> Unit, createCredit: () -> Unit,
    retryBalanceApplication: () -> Unit,
    creditNotes: InvoiceCreditNotesState, selectCreditNote: (String) -> Unit,
    creditedQuantities: Map<String, String>, quantityHistoryLoading: Boolean, quantityHistoryError: String?,
    retryCreditNotes: () -> Unit, previousCreditNotes: () -> Unit, nextCreditNotes: () -> Unit,
    state: InvoiceDetailState, retry: () -> Unit, close: () -> Unit,
    printInvoice: () -> Unit, printLoading: Boolean, printError: String?,
    beginVoid: () -> Unit, changeReason: (String) -> Unit, cancelVoid: () -> Unit, confirmVoid: () -> Unit,
) {
    FormDialog("Invoice", close, dismissEnabled = !state.voidSubmitting && !state.issueSubmitting) {
        ErrorText(reviseNotice)
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                ErrorText(state.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            state.invoice != null -> {
                val invoice = state.invoice
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Badge(invoice.status ?: "—")
                    if (invoice.status == "ISSUED") Badge(invoicePaymentLabel(invoice.paymentStatus ?: "—"))
                    if (invoice.isOverdue) Badge("Overdue")
                }
                val replaced = invoice.replacedBy
                replaced?.let { replacement ->
                    Panel(Modifier.fillMaxWidth()) {
                        Text(L("Voided, replaced by") + " " + replacement.invoiceNumber.detailValue(), color = MaterialTheme.colorScheme.error)
                        TextButton({ openInvoice(replacement.id) }) { Text(L("Open invoice")) }
                    }
                }
                invoice.revisionOf?.let { original ->
                    TextButton({ openInvoice(original.id) }) { Text(L("Replaces") + " " + original.invoiceNumber.detailValue()) }
                }
                val document = invoice.toDocumentState()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(printInvoice, enabled = !printLoading) { Text(L(if (printLoading) "Preparing…" else "Preview / print")) }
                    if (printLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                printError?.let { ErrorText(it) }
                InvoiceDocument(document)
                InvoiceBalanceSummary(document)
                if (creditedQuantities.isNotEmpty() || quantityHistoryLoading || quantityHistoryError != null) {
                    Panel {
                        SectionLabel("Item quantities credited")
                        Text(L("Issued credit note quantities reduce the amount still creditable on each invoice line."), color = Muted)
                        if (quantityHistoryLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        quantityHistoryError?.let { ErrorText(it) }
                        if (creditedQuantities.isNotEmpty()) DataTable(
                            listOf("Description", "Invoiced", "Credited", "Remaining"),
                            invoice.items.mapNotNull { item ->
                                val id = item.id ?: return@mapNotNull null
                                val credited = creditedQuantities[id]?.let(::quantityUnits) ?: 0L
                                if (credited == 0L) return@mapNotNull null
                                val original = item.quantity?.let(::quantityUnits) ?: return@mapNotNull null
                                listOf(item.descriptionWithColor().detailValue(), item.quantity, quantityFromUnits(credited), quantityFromUnits((original - credited).coerceAtLeast(0L)))
                            }, null,
                        )
                    }
                }
                if (!state.voidConfirming && recordPayment != null) Action("Record payment", recordPayment)
                if (invoice.status == "ISSUED" || invoice.status == "VOIDED") InvoicePaymentsSection(invoice.id)
                InvoiceCreditNotesSection(creditNotes, showEmpty = document.credited != null,
                    select = selectCreditNote, retry = retryCreditNotes,
                    previous = previousCreditNotes, next = nextCreditNotes)
                if (replaced == null) {
                    if (state.canIssue) {
                        if (!state.issueConfirming) {
                            Action("Edit server draft", editDraft, false)
                            TextButton(deleteDraft, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(L("Delete draft")) }
                            Action("Issue invoice", beginIssue)
                        }
                        else Panel {
                            Text(L("Issuing fixes the invoice and may deduct stock. Continue?"))
                            if (state.issueSubmitting) LinearProgressIndicator()
                            if (state.issueLocked && !state.issueSubmitting)
                                Text(L("Submission is locked for safe retry. Retry with the same values."))
                            Button(confirmIssue, enabled = !state.issueSubmitting) { Text(L("Confirm issue")) }
                            TextButton(cancelIssue, enabled = !state.issueSubmitting && !state.issueLocked) { Text(L("Cancel")) }
                        }
                    }
                    ErrorText(state.issueError)
                    if (state.issuePriceConflict) Text(L(CATALOG_PRICE_HINT), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (state.balanceApplicationFailed) TextButton(retryBalanceApplication) { Text(L("Retry")) }
                    if (state.issueBlocked) TextButton(retry) { Text(L("Reload invoice details")) }
                    if (invoice.status == "ISSUED" && invoice.canVoid == true && !state.voidConfirming && !state.voided)
                        Action("Revise", revise, false)
                    if (invoice.status == "ISSUED" && !state.voidConfirming)
                        Action("Create credit note", createCredit, false)
                    InvoiceVoidActions(state, beginVoid, changeReason, cancelVoid, confirmVoid, retry)
                }
            }
        }
    }
}
