package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.colors.presentation.ColorCodeField
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerArchivedNotice
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPicker
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.presentation.selection.ProductPicker
import org.bayoumebytes.ledgerflow.features.products.presentation.selection.ProductSelector

private data class DraftLine(
    val id: String,
    val body: JsonObject,
    val original: JsonObject = body,
    /** The code belongs to a saved color, so its name and swatch are not editable. */
    val savedColor: Boolean = body.text("colorCode").isNotBlank(),
)

@Composable
internal fun ServerInvoiceDraftForm(
    body: JsonObject,
    close: () -> Unit,
    save: (JsonObject) -> Unit,
    saving: Boolean = false,
    /** The server refused the last save because the customer is archived. */
    archivedConflict: Boolean = false,
    /** Set to revise an issued invoice: customer and currency are fixed, notes and a reason are added. */
    revision: RevisionContext? = null,
) {
    val scope = rememberCoroutineScope()
    val picker = remember { CustomerPicker(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope) }
    val customer by picker.state.collectAsStateWithLifecycle()
    var currency by remember(body) { mutableStateOf(body.text("currency", "USD")) }
    var due by remember(body) { mutableStateOf(body.text("dueDate")) }
    var lines by remember(body) {
        mutableStateOf((body["items"] as? JsonArray)?.mapIndexed { index, item ->
            DraftLine(index.toString(), item.jsonObject)
        }.orEmpty())
    }
    var nextLineId by remember(body) { mutableIntStateOf(lines.size) }
    var notes by remember(body) { mutableStateOf(body.text("notes")) }
    var reason by remember(body) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val canCreateItems = canCreateCatalogItems(LocalCompanyRole.current)
    val productPicker = remember { ProductPicker(ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL), scope) }
    val products by productPicker.state.collectAsStateWithLifecycle()
    /** The new-item line that is being swapped for a catalog item. */
    var pickingFor by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(archivedConflict) { if (archivedConflict) picker.markArchivedConflict() }

    LaunchedEffect(picker, body) {
        if (revision != null) return@LaunchedEffect
        body.text("customerId").takeIf { it.isNotBlank() }?.let(picker::selectById)
        picker.ensureLoaded()
    }
    DisposableEffect(picker) { onDispose { picker.clear() } }

    fun changeLine(id: String, field: String, value: String) {
        lines = lines.map { line ->
            if (line.id == id) line.copy(body = JsonObject(line.body + (field to JsonPrimitive(value)))) else line
        }
    }

    FormDialog(if (revision != null) "Revise invoice" else "Edit server draft", close, dismissEnabled = !saving, footer = {
        Button(enabled = !saving && (revision != null || !customer.selectedArchived), onClick = {
            if (revision != null) {
                error = revisionError(lines.map { it.body }, currency, revision.issueDate, due, notes, reason)
                if (error == null) save(revisionRequest(reason, lines.map { it.body to it.original }, due, notes))
                return@Button
            }
            val customerId = customer.selected?.id
            val issueDate = body.text("issueDate")
            val valid = customerId != null && validDateRange(issueDate.ifBlank { due }, due) &&
                lines.size in 1..100 && lines.all {
                    validInvoiceQuantity(it.body.text("quantity")) &&
                        (it.body.text("productId").isNotEmpty() ||
                            it.body.text("description").isNotBlank() &&
                            validNewItemPrice(it.body.text("unitPrice"), currency))
                }
            if (!valid) {
                error = "Select a customer and enter valid dates, quantities and prices."
            } else if (lines.any { it.body.text("colorCode").isNotBlank() && it.body.text("hex").isNotBlank() && swatchArgb(it.body.text("hex").trim()) == null }) {
                error = "Enter the swatch as #RRGGBB."
            } else {
                save(buildJsonObject {
                    put("customerId", checkNotNull(customerId))
                    put("currency", currency)
                    put("dueDate", due)
                    put("items", JsonArray(lines.map { draftRequestItem(it.body, it.original) }))
                    body["issueDate"]?.let { put("issueDate", it) }
                })
            }
        }) { Text(L(if (revision != null) "Save revision" else "Save draft")) }
    }) {
        if (revision != null) {
            revision.invoiceNumber?.let { Text(it, style = LtrRecordTextStyle) }
            InfoRow("Customer", revision.customerName)
            InfoRow("Currency", currency)
        } else {
        Badge("DRAFT")
        Text(L("This edits a server draft using its current version. Notes cannot be changed here."), color = Muted)
        CustomerSelector(
            enabled = !saving,
            state = customer,
            onOpen = picker::ensureLoaded,
            onSearch = picker::search,
            onSelect = picker::select,
            onLoadMore = picker::loadMore,
            onRetry = picker::retry,
        )
        CustomerArchivedNotice(customer, onRestore = { picker.restoreSelected() })
        SelectField("Currency", currency, listOf("USD", "LBP"), { currency = listOf("USD", "LBP")[it] })
        }
        Field("Due date · YYYY-MM-DD", due, { due = it })
        lines.forEach { line ->
            key(line.id) {
                Panel(Modifier.fillMaxWidth()) {
                    // In a revision only lines added now are new items; loaded manual lines stay manual lines.
                    val newItem = revision == null || line.body.text(NEW_LINE) == "true"
                    if (line.body.text("productId").isNotEmpty()) {
                        InfoRow("Product", line.body.text("description").ifBlank { line.body.text(LINE_LABEL, line.body.text("productId")) })
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (newItem) Badge("New item")
                            Spacer(Modifier.weight(1f))
                            TextButton({
                                productPicker.search(line.body.text("description"))
                                pickingFor = if (pickingFor == line.id) null else line.id
                            }) { Text(L("Pick a catalog item")) }
                        }
                        if (pickingFor == line.id) ProductSelector(
                            label = "Pick a catalog item", state = products,
                            onOpen = productPicker::ensureLoaded, onSearch = productPicker::search,
                            onSelect = { product ->
                                if (product.currency != currency) error = "Products must use the invoice currency."
                                else {
                                    // The manual fields are dropped so a productId is never combined with createProduct.
                                    val kept = line.body.filterKeys { it in setOf("quantity", "discountPercent", "taxPercent", "fixedDiscountAmount") }
                                    val keep = if (revision == null) kept else kept + catalogLineFields(product.name, product.unitPrice)
                                    lines = lines.map { if (it.id == line.id) it.copy(body = JsonObject(keep + ("productId" to JsonPrimitive(product.id))), original = JsonObject(keep + ("productId" to JsonPrimitive(product.id)))) else it }
                                    pickingFor = null
                                    error = null
                                }
                            },
                            onLoadMore = productPicker::loadMore, onRetry = productPicker::retry,
                        )
                        Field("Description", line.body.text("description"), { changeLine(line.id, "description", it) })
                        Field("Unit", line.body.text("unit", DEFAULT_NEW_ITEM_UNIT), { changeLine(line.id, "unit", it) })
                        Field("Unit price", line.body.text("unitPrice"), { changeLine(line.id, "unitPrice", it) })
                        if (newItem) Text(L(NEW_ITEM_HELPER), color = Muted)
                    }
                    if (line.body.text("productId").isNotEmpty()) {
                        // The previous name and swatch belong to the previous code.
                        fun setColor(code: String, name: String?) {
                            val color = listOfNotNull("colorCode" to JsonPrimitive(code), name?.let { "colorName" to JsonPrimitive(it) })
                            lines = lines.map {
                                if (it.id == line.id) it.copy(body = JsonObject(it.body - "colorName" - "hex" + color), savedColor = name != null) else it
                            }
                        }
                        ColorCodeField(
                            "Color code (optional)", line.body.text("colorCode"),
                            onType = { setColor(it, null) },
                            onPick = { setColor(it.code, it.name) },
                        )
                        if (line.savedColor) InfoRow("Color", line.body.text("colorName"))
                        else if (line.body.text("colorCode").isNotBlank()) {
                            Field("Color name (optional)", line.body.text("colorName"), { changeLine(line.id, "colorName", it) })
                            Field("Swatch · #RRGGBB (optional)", line.body.text("hex"), { changeLine(line.id, "hex", it) })
                        }
                        if (revision == null && (line.original.isColorLine() || line.body.text("colorCode").isNotBlank())) {
                            Text(L("Saving applies the color's current price."), color = Muted)
                        }
                    }
                    Field("Quantity", line.body.text("quantity"), { changeLine(line.id, "quantity", it) })
                    if (revision != null) {
                        if (line.body.text("productId").isNotEmpty()) {
                            Field("Unit price", line.body.text("unitPrice"), { changeLine(line.id, "unitPrice", it) })
                        }
                        // A line keeps the kind of discount it was issued with; the two are never sent together.
                        if ("fixedDiscountAmount" in line.original) {
                            Field("Discount amount", line.body.text("fixedDiscountAmount"), { changeLine(line.id, "fixedDiscountAmount", it) })
                        } else {
                            Field("Discount · %", line.body.text("discountPercent"), { changeLine(line.id, "discountPercent", it) })
                        }
                        Field("Tax · %", line.body.text("taxPercent"), { changeLine(line.id, "taxPercent", it) })
                    }
                    TextButton({ lines = lines.filterNot { it.id == line.id } }) { Text(L("Remove")) }
                }
            }
        }
        if (revision != null && lines.size < 100) ProductSelector(
            label = "Add product", state = products,
            onOpen = productPicker::ensureLoaded, onSearch = productPicker::search,
            onSelect = { product ->
                if (product.currency != currency) error = "Products must use the invoice currency."
                else {
                    val added = JsonObject(
                        catalogLineFields(product.name, product.unitPrice) +
                            mapOf("productId" to JsonPrimitive(product.id), "quantity" to JsonPrimitive("1")),
                    )
                    lines = lines + DraftLine(nextLineId.toString(), added)
                    nextLineId += 1
                    error = null
                }
            },
            onLoadMore = productPicker::loadMore, onRetry = productPicker::retry,
        )
        if (canCreateItems) TextButton(
            {
                val id = nextLineId.toString()
                nextLineId += 1
                lines = lines + DraftLine(
                    id = id,
                    body = buildJsonObject {
                        put("description", "")
                        put("unit", "piece")
                        put("quantity", "1")
                        put("unitPrice", "")
                        if (revision != null) put(NEW_LINE, "true")
                    },
                )
            },
            enabled = lines.size < 100,
        ) { Text(L("Add new item")) }
        if (revision != null) {
            Field("Notes", notes, { notes = it }, single = false)
            Field("Reason for revision", reason, { reason = it }, single = false)
        }
        ErrorText(error)
        revision?.serverError?.let { ErrorText(it) }
        if (revision?.priceConflict == true) Text(L(REVISION_PRICE_HINT), color = Muted)
    }
}
