package org.bayoumebytes.ledgerflow.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.core.offline.OfflineServices
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import org.bayoumebytes.ledgerflow.app.navigation.*
import org.bayoumebytes.ledgerflow.app.presentation.LedgerViewModel
import org.bayoumebytes.ledgerflow.core.demo.*
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoiceBrowserViewModel
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoiceListViewModel
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.bayoumebytes.ledgerflow.features.auth.data.RegistrationRepository
import org.bayoumebytes.ledgerflow.features.auth.presentation.registration.*
import org.bayoumebytes.ledgerflow.features.auth.data.AuthRepository
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.AuthState
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.LoginViewModel
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.LoginScreen
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.presentation.list.ProductsViewModel
import org.bayoumebytes.ledgerflow.features.inventory.presentation.list.InventoryViewModel
import org.bayoumebytes.ledgerflow.features.products.presentation.stock.StockAttentionViewModel

import org.bayoumebytes.ledgerflow.features.reports.data.ReportsRepository
import org.bayoumebytes.ledgerflow.features.reports.presentation.ReportsViewModel
import org.bayoumebytes.ledgerflow.features.dashboard.presentation.DashboardMetricsViewModel

import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.presentation.list.CustomerListViewModel

import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository
import org.bayoumebytes.ledgerflow.features.statements.presentation.StatementsViewModel

import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.presentation.list.PaymentsViewModel
import org.bayoumebytes.ledgerflow.features.expenses.data.ExpenseRepository
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesViewModel
import org.bayoumebytes.ledgerflow.features.settings.data.SettingsRepository
import org.bayoumebytes.ledgerflow.features.settings.presentation.SettingsViewModel


@Composable
@DevelopmentEntryPoint
fun App() {

    val authRepository = remember { AuthRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    val registrationRepository = remember { RegistrationRepository(ApiClient.httpClient, ApiConfig.BASE_URL, authRepository) }
    val authViewModel: LoginViewModel = viewModel { LoginViewModel(authRepository) }
    val registrationVm: RegistrationViewModel = viewModel(key = "registration") { RegistrationViewModel(registrationRepository) }
    val registrationState by registrationVm.state.collectAsStateWithLifecycle()
    var registrationOpen by remember { mutableStateOf(false) }
    val authState by authViewModel.state.collectAsStateWithLifecycle()
    val signedIn = authState as? AuthState.SignedIn
    val identityKey = signedIn?.let { "${ApiConfig.BASE_URL}:${it.session.user.id}:${it.session.activeCompany?.id}:${it.session.activeCompany?.role}" }
    // Existing demo-only settings/expenses must not carry one user's local edits into another account.
    val vm: LedgerViewModel = viewModel(key = "presentation:${identityKey ?: "signed-out"}") { LedgerViewModel() }
    val state by vm.state.collectAsStateWithLifecycle()
    val store = vm.store

    val invoiceVm: InvoiceListViewModel = viewModel {
        InvoiceListViewModel(InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val invoiceBrowserVm: InvoiceBrowserViewModel = viewModel {
        InvoiceBrowserViewModel(InvoiceRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val invoiceBrowserState by invoiceBrowserVm.state.collectAsStateWithLifecycle()
    val customerVm: CustomerListViewModel = viewModel {
        CustomerListViewModel(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val customerState by customerVm.state.collectAsStateWithLifecycle()
    val paymentsVm: PaymentsViewModel = viewModel {
        PaymentsViewModel(PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val paymentsState by paymentsVm.state.collectAsStateWithLifecycle()
    val expensesVm: ExpensesViewModel = viewModel {
        ExpensesViewModel(ExpenseRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val expensesState by expensesVm.state.collectAsStateWithLifecycle()
    val statementsVm: StatementsViewModel = viewModel {
        StatementsViewModel(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), StatementRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val productsVm: ProductsViewModel = viewModel {
        ProductsViewModel(ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val productsState by productsVm.state.collectAsStateWithLifecycle()
    val inventoryVm: InventoryViewModel = viewModel {
        InventoryViewModel(ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val inventoryState by inventoryVm.state.collectAsStateWithLifecycle()
    val stockVm: StockAttentionViewModel = viewModel {
        StockAttentionViewModel(ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }

    val reportsRepository = remember { ReportsRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    val reportsVm: ReportsViewModel = viewModel {
        ReportsViewModel(reportsRepository, CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val reportsState by reportsVm.state.collectAsStateWithLifecycle()
    val metricsVm: DashboardMetricsViewModel = viewModel {
        DashboardMetricsViewModel(reportsRepository, CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val metricsState by metricsVm.state.collectAsStateWithLifecycle()
    val settingsVm: SettingsViewModel = viewModel(key = "settings:${identityKey ?: "signed-out"}") {
        SettingsViewModel(SettingsRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val settingsState by settingsVm.state.collectAsStateWithLifecycle()

    val invoiceState by invoiceVm.state.collectAsStateWithLifecycle()
    val stockState by stockVm.state.collectAsStateWithLifecycle()

    val connection by OfflineServices.runtime.state.collectAsStateWithLifecycle()
    var boundIdentity by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(identityKey) {
        // Hide the workspace until every previous-account presentation holder has been cleared.
        invoiceVm.clear(); stockVm.clear(); metricsVm.clear(); invoiceBrowserVm.clear()
        customerVm.clear(); inventoryVm.clear(); productsVm.clear(); statementsVm.clear(); paymentsVm.clear(); expensesVm.clear(); reportsVm.clear()
        boundIdentity = identityKey
    }
    LedgerTheme(state.theme) {
        CompositionLocalProvider(
            LocalArabic provides state.arabic,
            LocalLayoutDirection provides
                    if (state.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (registrationOpen) {
                    RegistrationScreen(
                        registrationState, registrationVm,
                        submit = { registrationVm.submit { registrationOpen = false; authViewModel.finishRegistration() } },
                        leave = {
                            val mayHaveSession = registrationState.phase != RegistrationPhase.EDITING
                            registrationVm.reset(); registrationOpen = false
                            if (mayHaveSession) authViewModel.signOut()
                        },
                        arabic = state.arabic, language = { store.preferences(arabic = !state.arabic) },
                    )
                } else when (val current = authState) {
                    AuthState.CheckingSession -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    is AuthState.SignedIn -> {
                        if (current.session.activeCompany == null) {
                            val setupVm: RegistrationViewModel = viewModel(key = "company-setup:${current.session.user.id}") { RegistrationViewModel(registrationRepository, current.session.user.id) }
                            val setupState by setupVm.state.collectAsStateWithLifecycle()
                            LaunchedEffect(current.session.user.id) { setupVm.existingAccount(current.session.user.id) }
                            RegistrationScreen(
                                setupState, setupVm,
                                submit = { setupVm.submit { authViewModel.finishRegistration() } },
                                leave = { setupVm.reset(); authViewModel.signOut() },
                                arabic = state.arabic, language = { store.preferences(arabic = !state.arabic) },
                                existingAccount = true,
                            )
                        } else if (boundIdentity != identityKey ||
                            (connection.scope?.userId != current.session.user.id || connection.scope?.companyId != current.session.activeCompany.id)) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        } else key(identityKey) { LedgerWorkspace(
                            state = state,
                            store = store,
                            session = current.session,
                            logout = authViewModel::signOut,
                            reconnect = authViewModel::reconnect,
                            settingsState = settingsState,
                            settingsVm = settingsVm,
                            invoiceState = invoiceState,
                            invoiceVm = invoiceVm,
                            invoiceBrowserState = invoiceBrowserState,
                            invoiceBrowserVm = invoiceBrowserVm,
                            customerState = customerState,
                            customerVm = customerVm,
                            inventoryState = inventoryState,
                            inventoryVm = inventoryVm,
                            productsState = productsState,
                            productsVm = productsVm,
                            statementsVm = statementsVm,
                            paymentsVm = paymentsVm,
                            paymentsState = paymentsState,
                            expensesVm = expensesVm,
                            expensesState = expensesState,
                            reportsVm = reportsVm,
                            reportsState = reportsState,
                            stockState = stockState,
                            retryStock = stockVm::loadStockAttention,
                            metricsState = metricsState,
                            selectPeriod = metricsVm::selectPeriod,
                            retryMetrics = metricsVm::load,
                        ) }
                    }

                    AuthState.SignedOut,
                    AuthState.SigningIn,
                    is AuthState.Error -> {
                        LoginScreen(
                            onSignIn = authViewModel::signIn,
                            onRegister = { registrationVm.reset(); registrationOpen = true },
                            busy = authState is AuthState.SigningIn,
                            error = when (val current = authState) {
                                is AuthState.Error -> current.message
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
