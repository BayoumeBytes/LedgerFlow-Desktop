package org.example.ktckmp.app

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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import org.example.ktckmp.app.navigation.*
import org.example.ktckmp.app.presentation.LedgerViewModel
import org.example.ktckmp.core.demo.*
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.core.network.ApiClient
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.invoices.data.InvoiceRepository
import org.example.ktckmp.features.invoices.presentation.list.InvoiceBrowserViewModel
import org.example.ktckmp.features.invoices.presentation.list.InvoiceListViewModel
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.example.ktckmp.features.auth.data.AuthRepository
import org.example.ktckmp.features.auth.presentation.login.AuthState
import org.example.ktckmp.features.auth.presentation.login.LoginViewModel
import org.example.ktckmp.features.auth.presentation.login.LoginScreen
import org.example.ktckmp.features.products.data.ProductRepository
import org.example.ktckmp.features.products.presentation.list.ProductsViewModel
import org.example.ktckmp.features.inventory.presentation.list.InventoryViewModel
import org.example.ktckmp.features.products.presentation.stock.StockAttentionViewModel

import org.example.ktckmp.features.reports.data.ReportsRepository
import org.example.ktckmp.features.dashboard.presentation.DashboardMetricsViewModel

import org.example.ktckmp.features.customers.data.CustomerRepository
import org.example.ktckmp.features.customers.presentation.list.CustomerListViewModel

import org.example.ktckmp.features.statements.data.StatementRepository
import org.example.ktckmp.features.statements.presentation.StatementsViewModel

import org.example.ktckmp.features.payments.data.PaymentRepository
import org.example.ktckmp.features.payments.presentation.list.PaymentsViewModel

@Composable
@DevelopmentEntryPoint
fun App() {
    val vm: LedgerViewModel = viewModel { LedgerViewModel() }
    val state by vm.state.collectAsStateWithLifecycle()
    val store = vm.store
    val authViewModel: LoginViewModel = viewModel {
        LoginViewModel(AuthRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }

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
        PaymentsViewModel(PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL), ReportsRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val paymentsState by paymentsVm.state.collectAsStateWithLifecycle()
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

    val metricsVm: DashboardMetricsViewModel = viewModel {
        DashboardMetricsViewModel(ReportsRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val metricsState by metricsVm.state.collectAsStateWithLifecycle()

    val authState by authViewModel.state.collectAsStateWithLifecycle()
    val invoiceState by invoiceVm.state.collectAsStateWithLifecycle()
    val stockState by stockVm.state.collectAsStateWithLifecycle()

    LaunchedEffect(authState) {
        if (authState is AuthState.SignedIn) {
            invoiceVm.loadInvoices()
            stockVm.loadStockAttention()
            metricsVm.load()
        } else {
            stockVm.clear()
            metricsVm.clear()
            invoiceBrowserVm.clear()
            customerVm.clear()
            inventoryVm.clear()
            productsVm.clear()
            statementsVm.clear()
            paymentsVm.clear()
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
                            session = current.session,
                            logout = authViewModel::signOut,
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
                            stockState = stockState,
                            retryStock = stockVm::loadStockAttention,
                            metricsState = metricsState,
                            selectPeriod = metricsVm::selectPeriod,
                            retryMetrics = metricsVm::load,
                        )
                    }

                    is AuthState.SessionCheckFailed -> {
                        LoginScreen(
                            onSignIn = authViewModel::signIn,
                            busy = authState is AuthState.SigningIn,
                            error = (authState as? AuthState.Error)?.message,
                            arabic = state.arabic,
                            language = { store.preferences(arabic = !state.arabic) },
                        )
                    }

                    AuthState.SignedOut,
                    AuthState.SigningIn,
                    is AuthState.Error -> {
                        LoginScreen(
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
