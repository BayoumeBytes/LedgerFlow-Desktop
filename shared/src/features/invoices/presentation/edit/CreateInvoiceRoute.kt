package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerArchivedNotice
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
import org.bayoumebytes.ledgerflow.features.invoices.data.CATALOG_PRICE_HINT
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository

@Composable
fun CreateInvoiceRoute(onSaved: (Boolean) -> Unit, onBusy: (Boolean) -> Unit, initialCustomer: CustomerDto? = null) {
    val scope = rememberCoroutineScope()
    val canCreateItems = canCreateCatalogItems(LocalCompanyRole.current)
    val presenter = remember(scope, initialCustomer?.id, canCreateItems) {
        CreateInvoicePresenter(
            InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            scope, initialCustomer, canCreateItems,
        )
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val customers by presenter.customerPicker.state.collectAsStateWithLifecycle()
    val products by presenter.productPicker.state.collectAsStateWithLifecycle()
    SideEffect { onBusy(state.saving) }
    DisposableEffect(Unit) { onDispose { onBusy(false) } }
    CreateInvoiceForm(
        state = state, update = presenter::update, updateLine = presenter::updateLine, addRow = presenter::addRow,
        switchToCatalog = presenter::switchToCatalog,
        submit = { presenter.submit(it, onSaved) },
        customerArchived = customers.selectedArchived,
        customerSelector = {
            CustomerSelector(
                enabled = !state.locked, state = customers,
                onOpen = presenter.customerPicker::ensureLoaded,
                onSearch = presenter.customerPicker::search,
                onSelect = presenter.customerPicker::select,
                onLoadMore = presenter.customerPicker::loadMore,
                onRetry = presenter.customerPicker::retry,
            )
            CustomerArchivedNotice(customers, onRestore = { presenter.customerPicker.restoreSelected() })
        },
        productSelector = {
            ProductSelector(
                enabled = !state.locked, state = products,
                onOpen = presenter.productPicker::ensureLoaded,
                onSearch = presenter.productPicker::search,
                onSelect = presenter::addProduct,
                onLoadMore = presenter.productPicker::loadMore,
                onRetry = presenter.productPicker::retry,
                onCreate = presenter::addNewItem.takeIf { canCreateItems },
            )
        },
    )
}

@Composable
private fun CreateInvoiceForm(
    state: CreateInvoiceState,
    update: (CreateInvoiceState) -> Unit,
    updateLine: (String, (ServerInvoiceLine) -> ServerInvoiceLine) -> Unit,
    addRow: (String) -> Unit,
    switchToCatalog: (String) -> Unit,
    submit: (Boolean) -> Unit,
    customerArchived: Boolean,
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
    var collapsed by remember { mutableStateOf(setOf<String>()) }
    state.lines.groupBy { it.groupId }.forEach { (productId, rows) ->
        key(productId) {
            val open = productId !in collapsed
            val first = rows.first()
            if (first.newItem) {
                NewItemPanel(
                    first, state.locked,
                    change = { updateLine(first.key, it) },
                    switchToCatalog = { switchToCatalog(first.key) },
                    remove = { update(state.copy(lines = state.lines.filterNot { it.key == first.key })) },
                )
            } else Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ collapsed = if (open) collapsed + productId else collapsed - productId }) { Text(if (open) "▴" else "▾") }
                    Column(Modifier.weight(1f)) {
                        Text(first.name, style = RecordTextStyle)
                        Text(first.unitPrice.display(first.currency) + if (rows.size > 1) " · ${rows.size} ${L("rows")}" else "", color = Muted)
                    }
                    TextButton({ update(state.copy(lines = state.lines.filterNot { it.groupId == productId })) }, enabled = !state.locked) { Text(L("Remove")) }
                }
                if (open) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    rows.forEach { line ->
                        key(line.key) {
                            InvoiceLineRow(line, rows.size > 1, state.locked,
                                change = { updateLine(line.key, it) },
                                remove = { update(state.copy(lines = state.lines.filterNot { it.key == line.key })) })
                        }
                    }
                    TextButton({ addRow(rows.last().key) }, enabled = !state.locked) { Text("+ " + L("Add")) }
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Switching clears the value so an amount is never silently read as a percentage.
            OutlinedButton(
                { update(state.copy(discountIsPercent = !state.discountIsPercent, discount = "0")) },
                enabled = !state.locked,
            ) { Text(if (state.discountIsPercent) "%" else state.currency) }
            InvoiceInput("Discount", state.discount, { update(state.copy(discount = it)) }, !state.locked, Modifier.weight(1f))
        }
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
    if (state.priceConflict) Text(L(CATALOG_PRICE_HINT), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    if (state.locked && !state.saving) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
    if (state.draftSaved && !state.posted) Text(L("Draft saved. If posting failed, retry Post invoice or keep it as a draft."), color = Muted)
    if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Action("Save draft", { submit(false) }, primary = false, enabled = !state.saving && !state.posted && !customerArchived)
        Action("Post invoice", { submit(true) }, enabled = !state.saving && !customerArchived)
    }
}

/** One table row of a product: [color | quantity | custom unit price]. */
@Composable
internal fun InvoiceLineRow(
    line: ServerInvoiceLine, removable: Boolean, locked: Boolean,
    change: ((ServerInvoiceLine) -> ServerInvoiceLine) -> Unit, remove: () -> Unit,
) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(2f)) {
                ColorCodeField(
                    "Color (optional)", line.colorCode,
                    onType = { value ->
                        change { it.copy(colorCode = value, colorName = if (it.savedColor) "" else it.colorName, savedColor = false, variantId = null) }
                    },
                    onPick = { color ->
                        change { it.copy(colorCode = color.code, colorName = color.name, hex = "", savedColor = true, variantId = null) }
                    },
                    enabled = !locked,
                )
            }
            InvoiceInput("Quantity", line.quantity, { value -> change { it.copy(quantity = value) } }, !locked, Modifier.weight(1f))
            InvoiceInput("Unit price", line.customPrice, { value -> change { it.copy(customPrice = value) } }, !locked, Modifier.weight(1.2f), placeholder = line.unitPrice)
            if (removable) TextButton(remove, enabled = !locked) { Text("✕") }
        }
        if (!line.savedColor && line.colorCode.isNotBlank()) {
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InvoiceInput("Color name (optional)", line.colorName, { value -> change { it.copy(colorName = value) } }, !locked, Modifier.weight(1f))
                InvoiceInput("Swatch · #RRGGBB (optional)", line.hex, { value -> change { it.copy(hex = value) } }, !locked, Modifier.weight(1f))
            }
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

/** A line for an item that is not in the catalog yet: [name | unit | quantity | unit price]. */
@Composable
internal fun NewItemPanel(
    line: ServerInvoiceLine, locked: Boolean,
    change: ((ServerInvoiceLine) -> ServerInvoiceLine) -> Unit, switchToCatalog: () -> Unit, remove: () -> Unit,
    /** False for a manual line that was already invoiced, which creates nothing. */
    isNew: Boolean = true,
) {
    Panel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isNew) Badge("New item")
            Spacer(Modifier.weight(1f))
            TextButton(switchToCatalog, enabled = !locked) { Text(L("Pick a catalog item")) }
            TextButton(remove, enabled = !locked) { Text(L("Remove")) }
        }
        InvoiceInput("Item name", line.name, { value -> change { it.copy(name = value.take(255)) } }, !locked)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            InvoiceInput("Unit", line.unit, { value -> change { it.copy(unit = value.take(255)) } }, !locked, Modifier.weight(1f))
            InvoiceInput("Quantity", line.quantity, { value -> change { it.copy(quantity = value) } }, !locked, Modifier.weight(1f))
            InvoiceInput("Unit price", line.customPrice, { value -> change { it.copy(customPrice = value) } }, !locked, Modifier.weight(1.2f))
        }
        if (isNew) Text(L(NEW_ITEM_HELPER), color = Muted, modifier = Modifier.padding(top = 8.dp))
    }
}

internal const val NEW_ITEM_HELPER =
    "This item will be added to your catalog when the invoice is issued, and its stock will be received automatically."

@Composable
internal fun InvoiceInput(
    label: String, value: String, change: (String) -> Unit, enabled: Boolean,
    modifier: Modifier = Modifier, singleLine: Boolean = true, placeholder: String? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = change, label = { Text(L(label)) },
        placeholder = placeholder?.let { { Text(it) } },
        modifier = modifier.fillMaxWidth(), enabled = enabled, singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
    )
}

private fun previewMoney(minorUnits: Long?, currency: String): String {
    if (minorUnits == null) return "—"
    val decimal = "${minorUnits / 100}.${(minorUnits % 100).toString().padStart(2, '0')}"
    return decimal.display(currency)
}
