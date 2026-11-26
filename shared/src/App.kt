package org.example.ktckmp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import kotlinx.coroutines.launch
import org.example.ktckmp.app.*
import org.example.ktckmp.core.demo.*
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.auth.AuthApi
import org.example.ktckmp.features.auth.AuthState
import org.example.ktckmp.features.auth.AuthViewModel
import org.example.ktckmp.features.auth.Login

import org.example.ktckmp.features.dashboard.Dashboard
import org.example.ktckmp.features.invoices.InvoiceApi
import org.example.ktckmp.features.invoices.InvoiceDto
import org.example.ktckmp.features.invoices.InvoiceUiState
import org.example.ktckmp.features.invoices.InvoiceViewModel
import org.example.ktckmp.features.records.*
import org.example.ktckmp.features.settings.*
import org.jetbrains.compose.reload.DevelopmentEntryPoint


val Pages =
    listOf(
        "Dashboard",
        "Invoices",
        "Customers",
        "Products",
        "Inventory",
        "Payments",
        "Statements",
        "Expenses",
        "Reports",
        "Settings",
    )

data class Editor(val kind: String, val id: Int = 0, val customerId: Int = 0)

@Composable
@DevelopmentEntryPoint
fun App() {
    val vm: LedgerViewModel = viewModel { LedgerViewModel() }
    val state by vm.state.collectAsStateWithLifecycle()
    val store = vm.store
    val authViewModel: AuthViewModel = viewModel {
        AuthViewModel(AuthApi(ApiConfig.authHttpClient, ApiConfig.BASE_URL))
    }

    val invoiceVm: InvoiceViewModel = viewModel {
        InvoiceViewModel(InvoiceApi(ApiConfig.authHttpClient, ApiConfig.BASE_URL))
    }

    val authState by authViewModel.state.collectAsStateWithLifecycle()
    val invoiceState by invoiceVm.state.collectAsStateWithLifecycle()

    LaunchedEffect(authState) {
        if (authState is AuthState.SignedIn) {
            invoiceVm.loadInvoices()
        }
    }
    LedgerTheme(state.theme) {
        CompositionLocalProvider(
            LocalArabic provides state.arabic,
            LocalLayoutDirection provides
                    if (state.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                when (val current = authState) {
                    AuthState.CheckingSession -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    is AuthState.SignedIn -> {
                        LedgerWorkspace(
                            state = state,
                            store = store,
                            user = current.user,
                            logout = authViewModel::signOut,
                            invoiceState = invoiceState,
                            invoiceVm = invoiceVm,
                        )
                    }

                    is AuthState.SessionCheckFailed -> {
                        Login(
                            onSignIn = authViewModel::signIn,
                            busy = authState is AuthState.SigningIn,
                            error = (authState as? AuthState.Error)?.message,
                            arabic = state.arabic,
                            language = { store.preferences(arabic = !state.arabic) },
                        )
                    }

                    AuthState.SignedOut,
                    AuthState.SigningIn,
                    AuthState.SessionCheckFailed,
                    is AuthState.Error -> {
                        Login(
                            onSignIn = authViewModel::signIn,
                            busy = authState is AuthState.SigningIn,
                            error = when (val current = authState) {
                                is AuthState.Error -> current.message
                                AuthState.SessionCheckFailed ->
                                    "Could not verify your session. Please try signing in."

                                else -> null
                            },
                            arabic = state.arabic,
                            language = {
                                store.preferences(arabic = !state.arabic)
                            },
                        )
                    }

                }
            }
        }
    }


}

@Composable
fun LedgerWorkspace(
    state: DemoState,
    store: DemoStore,
    user: CurrentUser,
    logout: () -> Unit,
    invoiceState: InvoiceUiState, invoiceVm: InvoiceViewModel
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val page = backStack?.destination?.route ?: "Dashboard"

    var editor by remember { mutableStateOf<Editor?>(null) }
    var detail by remember { mutableStateOf<Editor?>(null) }
    var selectedApiInvoice by remember {
        mutableStateOf<InvoiceDto?>(null)
    }

    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun notify(message: String) {
        scope.launch { snack.showSnackbar(message) }
    }

    val allowed =
        Pages.filter {
            state.role != DemoRole.Salesperson || it !in listOf("Expenses", "Reports", "Settings")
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
                if (!compact) Sidebar(state, page, allowed, ::navigate, user)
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
                                    user.company?.companyName ?: "need to create company",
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
                                        L("Demo sync"),
                                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                var menu by remember { mutableStateOf(false) }
                                Box {
                                    TextButton({ menu = true }) {
                                        Surface(color = Color(0xFFEDF0E7), shape = CircleShape) {
                                            Text(
                                                "NK",
                                                Modifier.padding(9.dp),
                                                color = Color(0xFF53604D),
                                                fontSize = 11.sp,
                                            )
                                        }
                                        if (!compact) {
                                            Spacer(Modifier.width(9.dp))
                                            Text(
                                                user.fullName,
                                                style = RecordTextStyle,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    }
                                    DropdownMenu(menu, { menu = false }) {
                                        DemoRole.entries.forEach { role ->
                                            DropdownMenuItem(
                                                text = { Text(L(role.name)) },
                                                onClick = {
                                                    menu = false
                                                    store.preferences(role = role)
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Text(L("Simulate update from another device"))
                                            },
                                            onClick = {
                                                menu = false
                                                notify(store.simulateUpdate())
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
                    NavHost(
                        navController = nav,
                        startDestination = "Dashboard",
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize(),
                    ) {
                        (Pages + "More").forEach { route ->
                            composable(route) {
                                if (route !in allowed && route != "More") {
                                    Column(Modifier.padding(24.dp)) {
                                        Text(
                                            L("This page is hidden for the salesperson demo role.")
                                        )
                                        TextButton({ navigate("Dashboard") }) {
                                            Text(L("Dashboard"))
                                        }
                                    }
                                } else {
                                    when (route) {
                                        "Dashboard" ->
                                            Dashboard(
                                                state,
                                                { editor = it },
                                                { navigate(it) },
                                                { detail = it },
                                                invoiceState = invoiceState,
                                                retryInvoices = invoiceVm::loadInvoices,
                                                onInvoiceClick = { selectedApiInvoice = it }
                                            )

                                        "Settings" ->
                                            SettingsScreen(
                                                state,
                                                store,
                                                logout,
                                            ) { notify(store.simulateUpdate()) }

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
                                            RecordsScreen(
                                                route,
                                                state,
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
                    invoice = invoice,
                    close = { selectedApiInvoice = null },
                )
            }
            editor?.let { value ->
                key(value) { EditorDialog(value, state, store, { editor = null }, { notify(it) }) }
            }
        }
    }
}

@Composable
private fun Sidebar(
    state: DemoState,
    page: String,
    pages: List<String>,
    navigate: (String) -> Unit,
    user: CurrentUser
) {
    Column(
        Modifier
            .width(218.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 12.dp),
        ) {
            Surface(shape = RoundedCornerShape(8.dp), color = Teal) {
                Glyph(
                    "Invoices", Modifier
                        .padding(7.dp)
                        .size(22.dp), Color.White
                )
            }
            Text(
                "LedgerDesk",
                Modifier.padding(start = 9.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(top = 16.dp, bottom = 24.dp)
                .fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    user.company?.companyName ?: "need to create company",
                    style = RecordTextStyle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    L("Business workspace") + " · USD",
                    fontSize = 10.sp,
                    color = Muted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                L("WORKSPACE"),
                fontSize = 9.sp,
                color = Muted,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(10.dp),
            )
            pages.forEach { p ->
                if (p == "Expenses") {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        L("MANAGEMENT"),
                        fontSize = 9.sp,
                        color = Muted,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Surface(
                    onClick = { navigate(p) },
                    shape = RoundedCornerShape(7.dp),
                    color = if (page == p) Teal.copy(alpha = .1f) else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Glyph(
                            p,
                            color = if (page == p) Teal else Muted,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            L(p),
                            fontSize = 12.sp,
                            color = if (page == p) Teal else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (page == p) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
