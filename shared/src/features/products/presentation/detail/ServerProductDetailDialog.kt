package org.bayoumebytes.ledgerflow.features.products.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.presentation.edit.ProductEditorDialog
import org.bayoumebytes.ledgerflow.features.inventory.data.InventoryRepository
import org.bayoumebytes.ledgerflow.features.inventory.presentation.listedVariants
import org.bayoumebytes.ledgerflow.features.inventory.presentation.stockStatus
import org.bayoumebytes.ledgerflow.features.products.data.ProductVariantRepository
import org.bayoumebytes.ledgerflow.features.products.presentation.variants.*
import org.bayoumebytes.ledgerflow.features.colors.data.ColorRepository
import org.bayoumebytes.ledgerflow.features.colors.presentation.colorAccess
import org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment.StockAdjustmentDialog
import org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment.stockReasonLabel

private enum class ProductDialogMode { Details, Edit, Adjustment }

@Composable
fun ServerProductDetailDialog(product: ProductListItemDto, close: () -> Unit, onChanged: () -> Unit = {}, allowNegativeStock: Boolean? = null, role: String? = null) {
    val scope = rememberCoroutineScope()
    val presenter = remember(product.id, scope) {
        ProductDetailPresenter(ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL), InventoryRepository(ApiClient.httpClient, ApiConfig.BASE_URL), product.id, scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val variantsPresenter = remember(product.id, scope) {
        VariantsPresenter(ProductVariantRepository(ApiClient.httpClient, ApiConfig.BASE_URL), ColorRepository(ApiClient.httpClient, ApiConfig.BASE_URL), product.id, scope)
    }
    val variantsState by variantsPresenter.state.collectAsStateWithLifecycle()
    var tab by remember(product.id) { mutableStateOf(0) }
    var adjustVariantId by remember(product.id) { mutableStateOf<String?>(null) }
    var mode by remember(product.id) { mutableStateOf(ProductDialogMode.Details) }
    LaunchedEffect(presenter) { presenter.load() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    val current = state.product
    when {
        mode == ProductDialogMode.Edit && current != null -> ProductEditorDialog(current,
            close = { mode = ProductDialogMode.Details }, onSaved = {
                presenter.acceptProduct(it); mode = ProductDialogMode.Details; onChanged()
            })
        mode == ProductDialogMode.Adjustment && current != null -> StockAdjustmentDialog(current,
            close = { mode = ProductDialogMode.Details }, onSaved = {
                mode = ProductDialogMode.Details; presenter.load(); onChanged()
            }, allowNegativeStock = allowNegativeStock, initialVariantId = adjustVariantId)
        else -> ProductDetails(state, close, presenter::load, presenter::loadMovements,
            edit = { mode = ProductDialogMode.Edit }, adjust = { variantId -> adjustVariantId = variantId; mode = ProductDialogMode.Adjustment },
            tab = tab, selectTab = { tab = it },
            variants = { loaded ->
                VariantsTab(variantsState, variantsPresenter, loaded.currency, colorAccess(role).canCreate) {
                    presenter.refresh(); onChanged()
                }
            })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductDetails(
    state: ProductDetailState, close: () -> Unit, retry: () -> Unit, movements: (Int) -> Unit,
    edit: () -> Unit, adjust: (variantId: String?) -> Unit,
    tab: Int, selectTab: (Int) -> Unit, variants: @Composable (ProductListItemDto) -> Unit,
) {
    FormDialog("Product details", close) {
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> { ErrorText(state.error); TextButton(retry) { Text(L("Retry")) } }
            state.product != null -> {
                val product = state.product
                if (product.tracksStock || product.hasVariants) TabRow(selectedTabIndex = tab) {
                    listOf("Details", "Variants").forEachIndexed { index, title ->
                        Tab(selected = tab == index, onClick = { selectTab(index) }, text = { Text(L(title)) })
                    }
                }
                if (tab == 1) {
                    variants(product)
                    return@FormDialog
                }
                Badge(stockStatus(product.isActive, product.tracksStock, product.quantity, product.isLowStock))
                Text(product.name, style = RecordTextStyle, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
                InfoRow("SKU", product.sku.detailValue())
                InfoRow("Category", product.category.detailValue())
                InfoRow("Unit", product.unit)
                InfoRow("Selling price", product.unitPrice.display(product.currency))
                InfoRow("Cost", product.costPrice?.display(product.currency) ?: "—")
                val quantity = state.balance?.quantity?.toString() ?: product.quantity.toString()
                InfoRow("Stock on hand", quantity, true)
                InfoRow("Low-stock threshold", product.lowStockThreshold?.toString() ?: "—")
                product.description?.takeIf { it.isNotBlank() }?.let { InfoRow("Description", it) }
                ErrorText(state.balanceError)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action("Edit product", edit, false)
                    Action("Adjust stock", { adjust(null) }, enabled = product.isActive && product.tracksStock)
                }
                val variants = state.balance?.variants
                if (variants != null) {
                    SectionLabel("Stock by color")
                    val listed = variants.listedVariants()
                    DataTable(
                        listOf("Code", "Name", "Stock", "Status"),
                        listed.map {
                            listOf(
                                it.variant!!.color.code, it.variant.color.name, it.quantity.toString(),
                                stockStatus(product.isActive && it.variant.isActive, product.tracksStock, it.quantity, it.isLowStock),
                            )
                        },
                        onRow = { index ->
                            val variant = listed[index].variant!!
                            if (product.isActive && product.tracksStock && variant.isActive) adjust(variant.id)
                        },
                        badges = setOf(3),
                        leading = { ColorSwatch(listed[it].variant!!.color.hex) },
                    )
                    Text(L("Select a color to adjust its stock."), color = Muted, fontSize = 12.sp)
                }
                SectionLabel("Stock movement history")
                when {
                    state.movementsLoading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    state.movementsError != null -> { ErrorText(state.movementsError); TextButton({ movements(state.movementPage) }) { Text(L("Retry")) } }
                    state.movements != null -> {
                        val history = state.movements
                        val codes = variants?.mapNotNull { row -> row.variant?.let { it.id to it.color.code } }?.toMap()
                        DataTable(
                            listOfNotNull("Date", "Color".takeIf { codes != null }, "Quantity", "Type", "Reference"),
                            history.data.map {
                                listOfNotNull(
                                    it.createdAt?.substringBefore('T').detailValue(),
                                    codes?.let { byId -> byId[it.variantId] ?: "—" },
                                    (if (it.quantityChange.isPositive) "+" else "") + it.quantityChange, stockReasonLabel(it.reason), it.reversalOfId ?: it.id,
                                )
                            }, null,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton({ movements(state.movementPage - 1) }, enabled = state.movementPage > 1) { Text(L("Previous")) }
                            Text(L("Page") + " ${state.movementPage} " + L("of") + " ${history.pagination.totalPages.coerceAtLeast(1)}")
                            TextButton({ movements(state.movementPage + 1) }, enabled = history.pagination.hasNextPage && state.movementPage < 100_000) { Text(L("Next")) }
                        }
                    }
                }
            }
        }
    }
}
