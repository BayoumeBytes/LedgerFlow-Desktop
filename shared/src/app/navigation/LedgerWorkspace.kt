package org.bayoumebytes.ledgerflow.app.navigation

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.navigation.compose.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoiceBrowserState
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoiceBrowserViewModel
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoicesScreen
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoiceListState
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoiceListViewModel
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.invoices.presentation.detail.ServerInvoiceDetailDialog
import org.bayoumebytes.ledgerflow.features.dashboard.presentation.Dashboard
import org.bayoumebytes.ledgerflow.features.settings.presentation.SettingsScreen
import org.bayoumebytes.ledgerflow.features.settings.presentation.SettingsState
import org.bayoumebytes.ledgerflow.features.settings.presentation.SettingsViewModel
import org.bayoumebytes.ledgerflow.features.statements.presentation.statementCustomer
import org.bayoumebytes.ledgerflow.app.*
import org.bayoumebytes.ledgerflow.core.demo.*
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.LoginResponse
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.dashboard.presentation.DashboardMetricsState
import org.bayoumebytes.ledgerflow.features.products.presentation.stock.StockAttentionState
import org.bayoumebytes.ledgerflow.features.products.presentation.detail.ServerProductDetailDialog

import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.list.CustomerListState
import org.bayoumebytes.ledgerflow.features.customers.presentation.list.CustomerListViewModel
import org.bayoumebytes.ledgerflow.features.customers.presentation.list.CustomersScreen
import org.bayoumebytes.ledgerflow.features.customers.presentation.detail.ServerCustomerDetailDialog

import org.bayoumebytes.ledgerflow.features.inventory.presentation.list.InventoryListState
import org.bayoumebytes.ledgerflow.features.inventory.presentation.list.InventoryViewModel
import org.bayoumebytes.ledgerflow.features.inventory.presentation.list.InventoryScreen
import org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment.StockAdjustmentDialog

import org.bayoumebytes.ledgerflow.features.products.presentation.list.ProductsListState
import org.bayoumebytes.ledgerflow.features.products.presentation.list.ProductsViewModel
import org.bayoumebytes.ledgerflow.features.products.presentation.list.ProductsScreen
import org.bayoumebytes.ledgerflow.features.products.presentation.edit.ProductEditorDialog

import org.bayoumebytes.ledgerflow.features.statements.presentation.StatementsScreen
import org.bayoumebytes.ledgerflow.features.statements.presentation.StatementsViewModel

import org.bayoumebytes.ledgerflow.features.payments.presentation.list.PaymentsScreen
import org.bayoumebytes.ledgerflow.features.payments.presentation.list.PaymentsViewModel
import org.bayoumebytes.ledgerflow.features.payments.presentation.list.PaymentsListState
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.PaymentRecordDialog
import org.bayoumebytes.ledgerflow.features.payments.presentation.detail.ServerPaymentDetailDialog
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesListState
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesViewModel
import org.bayoumebytes.ledgerflow.features.reports.presentation.ReportsState
import org.bayoumebytes.ledgerflow.features.reports.presentation.ReportsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerWorkspace(
    state: DemoState,
    store: DemoStore,
    session: LoginResponse,
    logout: () -> Unit,
    reconnect: suspend () -> Unit,
    settingsState: SettingsState,
    settingsVm: SettingsViewModel,
    invoiceState: InvoiceListState, invoiceVm: InvoiceListViewModel,
    invoiceBrowserState: InvoiceBrowserState,
    invoiceBrowserVm: InvoiceBrowserViewModel,
    customerState: CustomerListState,
    customerVm: CustomerListViewModel,
    inventoryState: InventoryListState,
    inventoryVm: InventoryViewModel,
    productsState: ProductsListState,
    productsVm: ProductsViewModel,
    statementsVm: StatementsViewModel,
    paymentsVm: PaymentsViewModel,
    paymentsState: PaymentsListState,
    expensesVm: ExpensesViewModel,
    expensesState: ExpensesListState,
    reportsVm: ReportsViewModel,
    reportsState: ReportsState,
    stockState: StockAttentionState,
    retryStock: () -> Unit,
    metricsState: DashboardMetricsState,
    selectPeriod: (Int) -> Unit,
    retryMetrics: () -> Unit,
) {
    val connection by org.bayoumebytes.ledgerflow.core.offline.OfflineServices.runtime.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val page = backStack?.destination?.route ?: "Dashboard"
    val userInitials = remember(session.user.fullName, session.user.username) {
        session.user.fullName.trim().split(Regex("\\s+"))
            .filter(String::isNotBlank)
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifBlank { session.user.username.take(2).uppercase() }
    }

    var editor by remember { mutableStateOf<Editor?>(null) }
    var detail by remember { mutableStateOf<Editor?>(null) }
    var selectedApiInvoice by remember {
        mutableStateOf<InvoiceListItemDto?>(null)
    }
    var selectedApiCustomer by remember { mutableStateOf<CustomerDto?>(null) }
    var selectedApiPaymentId by remember { mutableStateOf<String?>(null) }
    var productCreationOpen by remember { mutableStateOf(false) }
    var stockAdjustmentOpen by remember { mutableStateOf(false) }
    var selectedApiProduct by remember { mutableStateOf<ProductListItemDto?>(null) }

    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun notify(message: String) {
        scope.launch { snack.showSnackbar(message) }
    }

    fun refreshAfterInvoice(posted: Boolean) {
        invoiceBrowserVm.retry()
        invoiceVm.loadInvoices()
        customerVm.retry()
        retryMetrics()
        if (posted) { retryStock(); inventoryVm.refresh(); productsVm.refresh() }
    }

    fun inventoryChanged() {
        productsVm.refresh()
        inventoryVm.refresh()
        retryStock()
        retryMetrics()
    }

    fun paymentsChanged() {
        paymentsVm.refresh()
        invoiceBrowserVm.retry()
        invoiceVm.loadInvoices()
        customerVm.retry()
        retryMetrics()
        val statement = statementsVm.statement.state.value
        if (statement.customerId != null) statementsVm.statement.applyRange(statement.from, statement.to)
    }

    val allowed = Pages

    val statementState by statementsVm.statement.state.collectAsStateWithLifecycle()
    var correctionRefresh by remember { mutableIntStateOf(0) }
    var reconnecting by remember { mutableStateOf(false) }
    val refreshable = page in allowed && when (page) {
        "Dashboard", "Invoices", "Customers", "Inventory", "Products", "Payments", "Expenses", "Reports", "Credit notes", "Refunds" -> true
        "Statements" -> statementState.customerId != null
        else -> false
    }
    val loadingPage = reconnecting || when (page) {
        "Dashboard" -> invoiceState.loading || metricsState.loading || stockState.loading
        "Invoices" -> invoiceBrowserState.result.loading
        "Customers" -> customerState.loading
        "Inventory" -> inventoryState.loading
        "Products" -> productsState.loading
        "Payments" -> paymentsState.loading
        "Expenses" -> expensesState.loading
        "Reports" -> reportsState.loading
        "Statements" -> statementState.loading
        else -> false
    }

    suspend fun refreshPage(manual: Boolean) {
        if (!refreshable || loadingPage) return
        if (connection.offline) {
            reconnecting = true
            try { reconnect() } finally { reconnecting = false }
            if (nav.currentDestination?.route != page) return
        }
        when (page) {
            "Dashboard" -> {
                invoiceVm.loadInvoices()
                retryMetrics()
                if (manual) retryStock()
            }
            "Invoices" -> invoiceBrowserVm.refreshVisiblePage()
            "Customers" -> customerVm.refreshVisiblePage()
            "Inventory" -> inventoryVm.refresh()
            "Products" -> productsVm.refresh()
            "Payments" -> paymentsVm.refresh()
            "Expenses" -> expensesVm.refresh()
            "Reports" -> reportsVm.refresh()
            "Statements" -> statementsVm.statement.refresh()
            "Credit notes", "Refunds" -> correctionRefresh++
        }
    }

    val refreshCurrentPage by rememberUpdatedState<suspend (Boolean) -> Unit> { refreshPage(it) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(page, refreshable, lifecycle) {
        if (refreshable) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                refreshCurrentPage(false)
            }
        }
    }
    fun requestRefresh() {
        scope.launch { refreshCurrentPage(true) }
    }

    fun navigate(target: String) {
        nav.navigate(target) {
            launchSingleTop = true
            restoreState = true
            popUpTo("Dashboard") { saveState = true }
        }
    }
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .safeDrawingPadding()

    ) {
        val compact = maxWidth < 850.dp
        CompositionLocalProvider(LocalCompact provides compact) {
            Row(Modifier.fillMaxSize()) {
                if (!compact) Sidebar(state, page, allowed, ::navigate, session)
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snack) },
                    topBar = {
                        Column {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(
                                        horizontal = if (compact) 18.dp else 32.dp,
                                        vertical = 14.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    session.activeCompany?.companyName ?: "need to create company",
                                    style =
                                        MaterialTheme.typography.titleSmall.merge(RecordTextStyle),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    color = Teal.copy(alpha = .08f),
                                    shape = RoundedCornerShape(20.dp),
                                ) {
                                    Text(
                                        L(connection.message),
                                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (refreshable) {
                                    TextButton(
                                        onClick = ::requestRefresh,
                                        enabled = !loadingPage,
                                        modifier = Modifier.pointerInput(page, loadingPage) {
                                            if (loadingPage) return@pointerInput
                                            var distance = 0f
                                            detectVerticalDragGestures(
                                                onDragStart = { distance = 0f },
                                                onDragEnd = { if (distance >= 48.dp.toPx()) requestRefresh() },
                                                onVerticalDrag = { change, delta ->
                                                    change.consume()
                                                    distance += delta
                                                },
                                            )
                                        },
                                    ) { Text(L("Refresh")) }
                                }
                                Spacer(Modifier.width(14.dp))
                                var menu by remember { mutableStateOf(false) }
                                Box {
                                    TextButton({ menu = true }) {
                                        Surface(color = Color(0xFFEDF0E7), shape = CircleShape) {
                                            Text(
                                                userInitials,
                                                Modifier.padding(9.dp),
                                                color = Color(0xFF53604D),
                                                fontSize = 11.sp,
                                            )
                                        }
                                        if (!compact) {
                                            Spacer(Modifier.width(9.dp))
                                            Text(
                                                session.user.fullName,
                                                style = RecordTextStyle,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    }
                                    DropdownMenu(menu, { menu = false }) {
                                        DropdownMenuItem(
                                            text = { Text(L("Profile")) },
                                            onClick = {
                                                menu = false
                                                navigate("Profile")
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(L("Settings")) },
                                            onClick = {
                                                menu = false
                                                navigate("Settings")
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(L("Log out")) },
                                            onClick = logout,
                                        )
                                    }
                                }
                            }
                            if (session.activeCompany == null) Text(L("No active company. Company synchronization is paused."), Modifier.padding(horizontal = 20.dp))
                            else if (connection.offline) Text(L("Offline · cached data. Local drafts only; posting requires a verified connection."), Modifier.padding(horizontal = 20.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    },
                    bottomBar = {
                        if (compact)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                            ) {
                                listOf("Dashboard", "Invoices", "Customers", "Inventory", "More")
                                    .forEach { target ->
                                        NavigationBarItem(
                                            selected = page == target,
                                            onClick = { navigate(target) },
                                            icon = { Glyph(target, Modifier.size(20.dp)) },
                                            label = { Text(L(target), fontSize = 9.sp) },
                                        )
                                    }
                            }
                    },
                ) { padding ->
                    val refreshState = rememberPullToRefreshState()
                    PullToRefreshBox(
                        isRefreshing = refreshable && loadingPage,
                        onRefresh = { if (refreshable) requestRefresh() },
                        modifier = Modifier.padding(padding).fillMaxSize(),
                        indicator = {
                            if (refreshable) PullToRefreshDefaults.Indicator(
                                state = refreshState, isRefreshing = loadingPage,
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        },
                        state = refreshState,
                    ) {
                        NavHost(
                            navController = nav,
                            startDestination = "Dashboard",
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            (Pages + listOf("Profile", "Settings", "More")).forEach { route ->
                                composable(route) {
                                    if (route !in allowed && route !in setOf("More", "Profile", "Settings")) {
                                        Column(Modifier.padding(24.dp)) {
                                            Text(L("This page is unavailable."))
                                            TextButton({ navigate("Dashboard") }) {
                                                Text(L("Dashboard"))
                                            }
                                        }
                                    } else {
                                        when (route) {
                                            "Dashboard" -> {
                                                LaunchedEffect(Unit) { invoiceVm.loadInvoices(); retryStock(); retryMetrics() }
                                                Dashboard(
                                                    state,
                                                    { editor = it },
                                                    { navigate(it) },
                                                    { detail = it },
                                                    invoiceState = invoiceState,
                                                    retryInvoices = invoiceVm::loadInvoices,
                                                    onInvoiceClick = { selectedApiInvoice = it },
                                                    metricsState = metricsState,
                                                    selectPeriod = selectPeriod,
                                                    retryMetrics = retryMetrics,
                                                    stockState = stockState,
                                                    retryStock = retryStock,
                                                    onProductClick = { selectedApiProduct = it },
                                                )
                                            }

                                            "Invoices" -> {
                                                LaunchedEffect(Unit) { invoiceBrowserVm.ensureLoaded() }
                                                InvoicesScreen(
                                                    state = invoiceBrowserState,
                                                    edit = { editor = it },
                                                    detail = { selectedApiInvoice = it },
                                                    updateQuery = invoiceBrowserVm::setQuery,
                                                    previousPage = invoiceBrowserVm::previousPage,
                                                    nextPage = invoiceBrowserVm::nextPage,
                                                    retry = invoiceBrowserVm::retry,
                                                )
                                            }

                                            "Customers" -> {
                                                LaunchedEffect(Unit) { customerVm.ensureLoaded() }
                                                CustomersScreen(
                                                    state = customerState,
                                                    edit = { editor = it },
                                                    detail = { selectedApiCustomer = it },
                                                    setSearch = customerVm::setSearch,
                                                    previousPage = customerVm::previousPage,
                                                    nextPage = customerVm::nextPage,
                                                    retry = customerVm::retry,
                                                    offline = connection.offline,
                                                )
                                            }

                                            "Inventory" -> {
                                                LaunchedEffect(Unit) { inventoryVm.ensureLoaded() }
                                                InventoryScreen(
                                                    inventoryState, inventoryVm::search, inventoryVm::filter,
                                                    adjust = { stockAdjustmentOpen = true },
                                                    detail = { selectedApiProduct = it },
                                                    previous = inventoryVm::previousPage, next = inventoryVm::nextPage,
                                                    retry = inventoryVm::refresh,
                                                )
                                            }

                                            "Products" -> {
                                                LaunchedEffect(Unit) { productsVm.ensureLoaded() }
                                                ProductsScreen(
                                                    productsState, productsVm::search, productsVm::category,
                                                    add = { productCreationOpen = true },
                                                    detail = { selectedApiProduct = it },
                                                    previous = productsVm::previousPage, next = productsVm::nextPage,
                                                    retry = productsVm::refresh,
                                                )
                                            }

                                            "Statements" -> StatementsScreen(statementsVm)

                                            "Payments" -> {
                                                LaunchedEffect(Unit) { paymentsVm.ensureLoaded() }
                                                PaymentsScreen(paymentsState, paymentsVm,
                                                    create = { editor = Editor("Payment") },
                                                    detail = { selectedApiPaymentId = it },
                                                )
                                            }

                                            "Credit notes" -> org.bayoumebytes.ledgerflow.features.corrections.presentation.list.CorrectionsRoute(
                                                refunds = false, refreshRequest = correctionRefresh, onChanged = { paymentsChanged(); inventoryChanged() },
                                            )
                                            "Refunds" -> org.bayoumebytes.ledgerflow.features.corrections.presentation.list.CorrectionsRoute(
                                                refunds = true, refreshRequest = correctionRefresh, onChanged = ::paymentsChanged,
                                            )

                                            "Profile", "Settings" -> {
                                                LaunchedEffect(session.activeCompany?.id) {
                                                    session.activeCompany?.id?.let(settingsVm::ensureLoaded)
                                                }
                                                SettingsScreen(
                                                    s = state,
                                                    store = store,
                                                    settings = settingsState,
                                                    settingsVm = settingsVm,
                                                    logout = logout,
                                                    profile = route == "Profile",
                                                )
                                            }

                                            "More" ->
                                                Column(
                                                    Modifier
                                                        .verticalScroll(rememberScrollState())
                                                        .padding(20.dp)
                                                ) {
                                                    allowed
                                                        .filter {
                                                            it !in
                                                                    listOf(
                                                                        "Dashboard",
                                                                        "Invoices",
                                                                        "Customers",
                                                                        "Inventory",
                                                                    )
                                                        }
                                                        .forEach { p ->
                                                            ListItem(
                                                                headlineContent = { Text(L(p)) },
                                                                leadingContent = { Glyph(p) },
                                                                modifier =
                                                                    Modifier.clickable { navigate(p) },
                                                            )
                                                        }
                                                    TextButton(logout) { Text(L("Log out")) }
                                                }

                                            else ->
                                                RecordDestination(
                                                    route,
                                                    state,
                                                    expensesState,
                                                    expensesVm,
                                                    reportsState,
                                                    reportsVm,
                                                    { editor = Editor("Expense") },
                                                    !connection.offline,
                                                    { editor = it },
                                                    { detail = it },
                                                )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            detail?.let { value ->
                DetailDialog(
                    value,
                    state,
                    { detail = null },
                    {
                        detail = null
                        editor = it
                    },
                    {
                        detail = null
                        navigate("Statements")
                        statementCustomer.value = it
                    },
                    store,
                    { notify(it) },
                )
            }
            selectedApiInvoice?.let { invoice ->
                ServerInvoiceDetailDialog(
                    invoiceId = invoice.id,
                    close = { selectedApiInvoice = null },
                    onDraftChanged = { deleted ->
                        refreshAfterInvoice(false)
                        if (deleted) selectedApiInvoice = null
                    },
                    onIssued = {
                        refreshAfterInvoice(true)
                        val statement = statementsVm.statement.state.value
                        if (statement.customerId != null) statementsVm.statement.applyRange(statement.from, statement.to)
                        notify("Invoice issued.")
                    },
                    onCreditChanged = { paymentsChanged(); inventoryChanged() },
                    onPaymentSaved = { paymentsChanged(); notify("Payment recorded.") },
                    onVoided = {
                        refreshAfterInvoice(false)
                        val statement = statementsVm.statement.state.value
                        if (statement.customerId != null) statementsVm.statement.applyRange(statement.from, statement.to)
                        notify("Invoice voided.")
                    },
                )
            }
            selectedApiCustomer?.let { customer ->
                ServerCustomerDetailDialog(
                    customerId = customer.id,
                    close = { selectedApiCustomer = null },
                    onCustomerUpdated = { customerVm.retry(); notify("Customer saved.") },
                    onPaymentSaved = { paymentsChanged(); notify("Payment recorded.") },
                    onInvoiceSaved = { posted ->
                        refreshAfterInvoice(posted)
                        notify(if (posted) "Invoice posted." else "Invoice saved.")
                    },
                )
            }
            selectedApiPaymentId?.let { paymentId ->
                ServerPaymentDetailDialog(paymentId, close = { selectedApiPaymentId = null }, onChanged = ::paymentsChanged)
            }
            selectedApiProduct?.let { product ->
                ServerProductDetailDialog(product, close = { selectedApiProduct = null }, onChanged = ::inventoryChanged)
            }
            if (productCreationOpen) ProductEditorDialog(
                close = { productCreationOpen = false },
                onSaved = {
                    productCreationOpen = false
                    productsVm.refreshAfterCreate()
                    inventoryVm.refresh()
                    retryStock()
                    retryMetrics()
                    notify("Product saved.")
                },
            )
            if (stockAdjustmentOpen) StockAdjustmentDialog(
                close = { stockAdjustmentOpen = false },
                onSaved = { stockAdjustmentOpen = false; inventoryChanged(); notify("Stock adjusted.") },
            )
            editor?.let { value ->
                if (value.kind == "Payment") PaymentRecordDialog(
                    close = { editor = null },
                    onSaved = { receipts ->
                        editor = null
                        paymentsChanged()
                        selectedApiPaymentId = receipts.singleOrNull()?.id
                        notify("Payment recorded.")
                    },
                ) else key(value) { EditorDialog(value, state, store, { editor = null }, { notify(it) }, expensesVm = expensesVm, onInvoiceSaved = ::refreshAfterInvoice, onCustomerSaved = {
                    customerVm.refreshAfterCreate()
                    retryMetrics()
                }) }
            }
        }
    }
}
