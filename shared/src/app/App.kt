package org.bayoumebytes.ledgerflow.app

import org.bayoumebytes.ledgerflow.AppVersion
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
import org.bayoumebytes.ledgerflow.app.navigation.*
import org.bayoumebytes.ledgerflow.app.presentation.LedgerViewModel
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
import org.bayoumebytes.ledgerflow.features.auth.data.AccountDeletionRepository
import org.bayoumebytes.ledgerflow.features.auth.presentation.deletion.*
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.AuthState
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.LoginViewModel
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.EmailVerificationScreen
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.LoginScreen
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.presentation.list.ProductsViewModel
import org.bayoumebytes.ledgerflow.features.colors.data.ColorRepository
import org.bayoumebytes.ledgerflow.features.inventory.data.InventoryRepository
import org.bayoumebytes.ledgerflow.features.company.data.CompanyMembersRepository
import org.bayoumebytes.ledgerflow.features.company.presentation.MembersViewModel
import org.bayoumebytes.ledgerflow.features.colors.presentation.ColorsViewModel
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
import org.bayoumebytes.ledgerflow.features.settings.presentation.createUpdateChecker

private data class EmailVerificationUiState(
    val email: String,
    val maskedEmail: String?,
    val error: String?,
)

/** Holds latest*.yml and the installers they name. */
private const val UpdateFeedUrl =
    "https://objectstorage.me-jeddah-1.oraclecloud.com/n/axwvadmz7zkg/b/bucket-20261215-2118/o/"

@Composable
@DevelopmentEntryPoint
fun App(onColorScheme: (ColorScheme) -> Unit = {}) {

    val authRepository = remember { AuthRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    val registrationRepository =
        remember { RegistrationRepository(ApiClient.httpClient, ApiConfig.BASE_URL, authRepository) }
    val authViewModel: LoginViewModel = viewModel { LoginViewModel(authRepository) }
    val registrationVm: RegistrationViewModel =
        viewModel(key = "registration") { RegistrationViewModel(registrationRepository) }
    val registrationState by registrationVm.state.collectAsStateWithLifecycle()
    var registrationOpen by remember { mutableStateOf(false) }
    val authState by authViewModel.state.collectAsStateWithLifecycle()
    val signedIn = authState as? AuthState.SignedIn
    val identityKey =
        signedIn?.let { "${ApiConfig.BASE_URL}:${it.session.user.id}:${it.session.activeCompany?.id}:${it.session.activeCompany?.role}" }
    val appearanceVm: LedgerViewModel = viewModel { LedgerViewModel() }
    val appearance by appearanceVm.state.collectAsStateWithLifecycle()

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
    // Separate holder (and state) from the active list, so the two never share rows or pages.
    val archivedCustomerVm: CustomerListViewModel = viewModel(key = "archivedCustomers") {
        CustomerListViewModel(CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL), archived = true)
    }
    val archivedCustomerState by archivedCustomerVm.state.collectAsStateWithLifecycle()
    val paymentsVm: PaymentsViewModel = viewModel {
        PaymentsViewModel(PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val paymentsState by paymentsVm.state.collectAsStateWithLifecycle()
    val expensesVm: ExpensesViewModel = viewModel {
        ExpensesViewModel(ExpenseRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val expensesState by expensesVm.state.collectAsStateWithLifecycle()
    val statementsVm: StatementsViewModel = viewModel {
        StatementsViewModel(
            CustomerRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            StatementRepository(ApiClient.httpClient, ApiConfig.BASE_URL)
        )
    }
    val productsVm: ProductsViewModel = viewModel {
        ProductsViewModel(ProductRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val productsState by productsVm.state.collectAsStateWithLifecycle()
    val colorsVm: ColorsViewModel = viewModel {
        ColorsViewModel(ColorRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
    val membersVm: MembersViewModel = viewModel {
        MembersViewModel(CompanyMembersRepository(ApiClient.httpClient, ApiConfig.BASE_URL))
    }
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
        SettingsViewModel(
            SettingsRepository(ApiClient.httpClient, ApiConfig.BASE_URL),
            createUpdateChecker(UpdateFeedUrl),
            AppVersion.NAME,
        )
    }
    val settingsState by settingsVm.state.collectAsStateWithLifecycle()

    val invoiceState by invoiceVm.state.collectAsStateWithLifecycle()
    val stockState by stockVm.state.collectAsStateWithLifecycle()

    // One holder per account, so nothing about a deletion carries over to the next sign-in.
    var deleteAccountOpen by remember(signedIn?.session?.user?.id) { mutableStateOf(false) }
    val deletion = signedIn?.session?.user?.id?.let { userId ->
        viewModel<DeleteAccountViewModel>(key = "delete-account:$userId") {
            DeleteAccountViewModel(
                AccountDeletionRepository(ApiClient.httpClient, ApiConfig.BASE_URL, authRepository),
                userId,
            )
        }
    }
    val deletionState = deletion?.state?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(deletionState?.outcome) {
        deletionState?.outcome?.let { authViewModel.accountDeleted(it == DeletionOutcome.DELETED) }
    }

    var boundIdentity by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(identityKey) {
        // Hide the workspace until every previous-account presentation holder has been cleared.
        invoiceVm.clear(); stockVm.clear(); metricsVm.clear(); invoiceBrowserVm.clear()
        customerVm.clear(); archivedCustomerVm.clear(); inventoryVm.clear(); productsVm.clear(); statementsVm.clear(); paymentsVm.clear(); expensesVm.clear(); reportsVm.clear()
        colorsVm.clear()
        membersVm.clear()
        boundIdentity = identityKey
    }
    LedgerTheme(appearance.theme, appearance.arabic) {
        val colorScheme = MaterialTheme.colorScheme
        SideEffect { onColorScheme(colorScheme) }
        CompositionLocalProvider(
            LocalArabic provides appearance.arabic,
            LocalLayoutDirection provides
                    if (appearance.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (registrationOpen) {
                    RegistrationScreen(
                        registrationState,
                        registrationVm,
                        submit = {
                            registrationVm.submit {
                                registrationOpen = false; authViewModel.finishRegistration()
                            }
                        },
                        leave = {
                            val mayHaveSession = registrationState.phase != RegistrationPhase.EDITING
                            registrationVm.reset(); registrationOpen = false
                            if (mayHaveSession) authViewModel.signOut()
                        },
                        arabic = appearance.arabic,
                        language = { appearanceVm.preferences(arabic = !appearance.arabic) },
                    )
                } else when (val current = authState) {
                    AuthState.CheckingSession -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    is AuthState.SignedIn -> {
                        if (current.session.activeCompany == null) {
                            val setupVm: RegistrationViewModel =
                                viewModel(key = "company-setup:${current.session.user.id}") {
                                    RegistrationViewModel(
                                        registrationRepository,
                                        current.session.user.id
                                    )
                                }
                            val setupState by setupVm.state.collectAsStateWithLifecycle()
                            LaunchedEffect(current.session.user.id) { setupVm.existingAccount(current.session.user.id) }
                            RegistrationScreen(
                                setupState,
                                setupVm,
                                submit = { setupVm.submit { authViewModel.finishRegistration() } },
                                leave = { setupVm.reset(); authViewModel.signOut() },
                                arabic = appearance.arabic,
                                language = { appearanceVm.preferences(arabic = !appearance.arabic) },
                                existingAccount = true,
                                deleteAccount = { deleteAccountOpen = true },
                            )
                        } else if (boundIdentity != identityKey) {
                            Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        } else key(identityKey) {
                            LedgerWorkspace(
                                session = current.session,
                                logout = authViewModel::signOut,
                                deleteAccount = { deleteAccountOpen = true },
                                appearance = appearance,
                                setArabic = { appearanceVm.preferences(arabic = it) },
                                setTheme = { appearanceVm.preferences(theme = it) },
                                settingsState = settingsState,
                                settingsVm = settingsVm,
                                invoiceState = invoiceState,
                                invoiceVm = invoiceVm,
                                invoiceBrowserState = invoiceBrowserState,
                                invoiceBrowserVm = invoiceBrowserVm,
                                customerState = customerState,
                                customerVm = customerVm,
                                archivedCustomerState = archivedCustomerState,
                                archivedCustomerVm = archivedCustomerVm,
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
                                colorsVm = colorsVm,
                                membersVm = membersVm,
                            )
                        }
                    }

                    is AuthState.EmailVerificationRequired, is AuthState.VerifyingEmail -> {
                        val verification = when (val value = authState) {
                            is AuthState.EmailVerificationRequired -> EmailVerificationUiState(
                                email = value.email,
                                maskedEmail = value.maskedEmail,
                                error = value.error,
                            )

                            is AuthState.VerifyingEmail -> EmailVerificationUiState(
                                email = value.email,
                                maskedEmail = value.maskedEmail,
                                error = null,
                            )

                            else -> error("Unreachable auth state")
                        }
                        EmailVerificationScreen(
                            maskedEmail = verification.maskedEmail,
                            initialEmail = verification.email,
                            busy = authState is AuthState.VerifyingEmail,
                            error = verification.error,
                            verify = authViewModel::verifyEmail,
                            resend = authViewModel::resendVerification,
                            cancel = authViewModel::checkSession,
                        )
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
                            arabic = appearance.arabic,
                            language = {
                                appearanceVm.preferences(arabic = !appearance.arabic)
                            },
                        )
                    }

                }
                if (deletion != null && deletionState != null && deleteAccountOpen) {
                    DeleteAccountDialog(deletionState, deletion) { deleteAccountOpen = false }
                }
            }
        }
    }

}
