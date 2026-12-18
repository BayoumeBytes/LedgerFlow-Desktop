package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.products.presentation.selection.ProductSelector
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.colors.presentation.ColorCodeField
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository

@Composable
fun CreateInvoiceRoute(onSaved: (Boolean) -> Unit, onBusy: (Boolean) -> Unit, initialCustomer: CustomerDto? = null) {
    val scope = rememberCoroutineScope()
    val presenter = remember(scope, initialCustomer?.id) {
        CreateInvoicePresenter(
            InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            scope, initialCustomer,
        )
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val customers by presenter.customerPicker.state.collectAsStateWithLifecycle()
    val products by presenter.productPicker.state.collectAsStateWithLifecycle()
    SideEffect { onBusy(state.saving) }
    DisposableEffect(Unit) { onDispose { onBusy(false) } }
    CreateInvoiceForm(
        state = state, update = presenter::update, updateLine = presenter::updateLine,
        submit = { presenter.submit(it, onSaved) },
        customerSelector = {
            CustomerSelector(
                enabled = !state.locked, state = customers,
                onOpen = presenter.customerPicker::ensureLoaded,
                onSearch = presenter.customerPicker::search,
                onSelect = presenter.customerPicker::select,
                onLoadMore = presenter.customerPicker::loadMore,
                onRetry = presenter.customerPicker::retry,
            )
        },
        productSelector = {
            ProductSelector(
                enabled = !state.locked, state = products,
                onOpen = presenter.productPicker::ensureLoaded,
                onSearch = presenter.productPicker::search,
                onSelect = presenter::addProduct,
                onLoadMore = presenter.productPicker::loadMore,
                onRetry = presenter.productPicker::retry,
            )
        },
    )
}

@Composable
private fun CreateInvoiceForm(
    state: CreateInvoiceState,
    update: (CreateInvoiceState) -> Unit,
    updateLine: (String, (ServerInvoiceLine) -> ServerInvoiceLine) -> Unit,
    submit: (Boolean) -> Unit,
    customerSelector: @Composable () -> Unit,
    productSelector: @Composable () -> Unit,
) {
    customerSelector()
    if (state.locked) InfoRow("Currency", state.currency)
    else SelectField("Currency", state.currency, listOf("USD", "LBP"), {
        update(state.copy(currency = listOf("USD", "LBP")[it]))
    })
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        InvoiceInput("Issue date · YYYY-MM-DD", state.issueDate, { update(state.copy(issueDate = it)) }, !state.locked, Modifier.weight(1f))
        InvoiceInput("Due date · YYYY-MM-DD", state.dueDate, { update(state.copy(dueDate = it)) }, !state.locked, Modifier.weight(1f))
    }
    SectionLabel("Invoice items")
    productSelector()
    state.lines.forEach { line ->
        key(line.key) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(line.name, modifier = Modifier.weight(1f), style = RecordTextStyle)
                    TextButton({ update(state.copy(lines = state.lines.filterNot { it.key == line.key })) }, enabled = !state.locked) { Text(L("Remove")) }
                }
                InfoRow(if (line.isColorLine) "Product price (estimate)" else "Unit price", line.unitPrice.display(line.currency))
                ColorCodeField(
                    "Color code (optional)", line.colorCode,
                    onType = { value ->
                        updateLine(line.key) {
                            it.copy(colorCode = value, colorName = if (it.savedColor) "" else it.colorName, savedColor = false, variantId = null)
                        }
                    },
                    onPick = { color ->
                        updateLine(line.key) { it.copy(colorCode = color.code, colorName = color.name, hex = "", savedColor = true, variantId = null) }
                    },
                    enabled = !state.locked,
                )
                if (line.savedColor) InfoRow("Color", line.colorName)
                else if (line.colorCode.isNotBlank()) {
                    InvoiceInput("Color name (optional)", line.colorName, { value -> updateLine(line.key) { it.copy(colorName = value) } }, !state.locked)
                    InvoiceInput("Swatch · #RRGGBB (optional)", line.hex, { value -> updateLine(line.key) { it.copy(hex = value) } }, !state.locked)
                }
                InvoiceInput("Quantity", line.quantity, { value -> updateLine(line.key) { it.copy(quantity = value) } }, !state.locked)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        InvoiceInput("Invoice discount · %", state.discountPercent, { update(state.copy(discountPercent = it)) }, !state.locked, Modifier.weight(1f))
        InvoiceInput("Invoice tax · %", state.taxPercent, { update(state.copy(taxPercent = it)) }, !state.locked, Modifier.weight(1f))
    }
    val totals = state.previewTotals
    Panel(Modifier.fillMaxWidth()) {
        InfoRow("Subtotal", previewMoney(totals?.subtotal, state.currency))
        InfoRow("Discount", previewMoney(totals?.discount, state.currency))
        InfoRow("Tax", previewMoney(totals?.tax, state.currency))
        HorizontalDivider()
        InfoRow("Invoice total", previewMoney(totals?.total, state.currency), true)
        Text(L("Preview only. Final totals are calculated by the server."), color = Muted)
        if (state.lines.any { it.isColorLine }) Text(L("Color lines are estimated at the product price; the server applies each color's price."), color = Muted)
    }
    InvoiceInput("Notes", state.notes, { update(state.copy(notes = it)) }, !state.locked, singleLine = false)
    ErrorText(state.error)
    if (state.locked && !state.saving) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
    if (state.draftSaved && !state.posted) Text(L("Draft saved. If posting failed, retry Post invoice or keep it as a draft."), color = Muted)
    if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Action("Save draft", { submit(false) }, primary = false, enabled = !state.saving && !state.posted)
        Action("Post invoice", { submit(true) }, enabled = !state.saving)
    }
}

@Composable
private fun InvoiceInput(
    label: String, value: String, change: (String) -> Unit, enabled: Boolean,
    modifier: Modifier = Modifier, singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value, onValueChange = change, label = { Text(L(label)) },
        modifier = modifier.fillMaxWidth(), enabled = enabled, singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
    )
}

private fun previewMoney(minorUnits: Long?, currency: String): String {
    if (minorUnits == null) return "—"
    val decimal = "${minorUnits / 100}.${(minorUnits % 100).toString().padStart(2, '0')}"
    return decimal.display(currency)
}
