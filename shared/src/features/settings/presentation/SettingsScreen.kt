package org.bayoumebytes.ledgerflow.features.settings.presentation

import org.bayoumebytes.ledgerflow.AppVersion
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import coil3.compose.AsyncImage
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.preferences.AppAppearance
import org.bayoumebytes.ledgerflow.core.preferences.ThemeChoice
import org.bayoumebytes.ledgerflow.core.ui.Action
import org.bayoumebytes.ledgerflow.core.ui.ErrorText
import org.bayoumebytes.ledgerflow.core.ui.Field
import org.bayoumebytes.ledgerflow.core.ui.Glyph
import org.bayoumebytes.ledgerflow.core.ui.Heading
import org.bayoumebytes.ledgerflow.core.ui.LocalCompact
import org.bayoumebytes.ledgerflow.core.ui.Muted
import org.bayoumebytes.ledgerflow.core.ui.Panel
import org.bayoumebytes.ledgerflow.core.ui.PrivacyPolicyLink
import org.bayoumebytes.ledgerflow.core.ui.SectionLabel
import org.bayoumebytes.ledgerflow.core.ui.SelectField
import org.bayoumebytes.ledgerflow.features.settings.data.dto.CompanyProfileDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.FinanceSettingsDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.SettingsUserDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateCompanyProfileRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateFinanceSettingsRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateUserProfileRequest

@Composable
fun SettingsScreen(
    appearance: AppAppearance,
    setArabic: (Boolean) -> Unit,
    setTheme: (ThemeChoice) -> Unit,
    settings: SettingsState,
    settingsVm: SettingsViewModel,
    logout: () -> Unit,
    currentVersion: String = AppVersion.NAME,
    profile: Boolean = false,
    role: String? = null,
    /** Member management, supplied only for OWNER and ADMIN. */
    members: (@Composable () -> Unit)? = null,
    deleteAccount: () -> Unit = {},
) {
    var showUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.updateInfo) {
        showUpdateDialog = settings.updateInfo != null
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (LocalCompact.current) 18.dp else 30.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                if (profile) Heading("Profile", "Your account details.")
                else Heading("Settings", "Company and financial preferences.")
            }
            settings.message?.let { message ->
                item {
                    Text(L(message), color = MaterialTheme.colorScheme.primary, fontSize = MaterialTheme.typography.bodyMedium.fontSize)
                }
            }
            if (settings.loading && settings.user == null && settings.company == null) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.width(12.dp))
                        Text(L("Loading settings…"), color = Muted, fontSize = MaterialTheme.typography.bodyMedium.fontSize)
                    }
                }
            }
            settings.error?.let { error ->
                item {
                    Panel {
                        ErrorText(error)
                        Action("Retry", settingsVm::retry, primary = false)
                    }
                }
            }
            if (profile) {
                settings.user?.let { user ->
                    item {
                        UserProfilePanel(user, settings, settingsVm)
                    }
                }
            } else {
                settings.company?.let { company ->
                    item {
                        CompanyProfilePanel(company, settings, settingsVm)
                    }
                }
                settings.finance?.let { finance ->
                    item {
                        FinanceSettingsPanel(finance, settings, settingsVm, role)
                    }
                }
                members?.let { panel -> item { panel() } }
                item {
                    Panel {
                        SectionLabel("Appearance & language")
                        SelectField(
                            "Language",
                            if (appearance.arabic) "العربية" else "English",
                            listOf("English", "العربية"),
                            { setArabic(it == 1) },
                        )
                        Spacer(Modifier.height(12.dp))
                        SelectField(
                            "Theme",
                            appearance.theme.name,
                            ThemeChoice.entries.map { it.name },
                            { setTheme(ThemeChoice.entries[it]) },
                        )
                        Spacer(Modifier.height(12.dp))
                        Action(
                            "Check for updates",
                            { settingsVm.checkForUpdates() },
                            enabled = !settings.updateChecking && settings.updatePercent == null
                        )
                        settings.updatePercent?.let { percent ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                L("Downloading update…") + " $percent%",
                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        settings.updateError?.let { error ->
                            Spacer(Modifier.height(8.dp))
                            ErrorText(error)
                        }
                        settings.updateInfo?.let { info ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                L("Version") + " ${info.version} " + L("is available.") + " " + L("You're on") + " $currentVersion.",
                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            L("Appearance preferences are saved on this device."),
                            Modifier.padding(top = 8.dp),
                            fontSize = MaterialTheme.typography.bodySmall.fontSize,
                            color = Muted,
                        )
                    }
                }
                item {
                    Panel {
                        Action("Log out", logout, primary = false)
                        Spacer(Modifier.height(8.dp))
                        TextButton(deleteAccount) {
                            Text(L("Delete account"), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item { PrivacyPolicyLink() }
        }

        if (showUpdateDialog && settings.updateInfo != null) {
            UpdateDialog(
                updateInfo = settings.updateInfo,
                currentVersion = currentVersion,
                onDismiss = { showUpdateDialog = false; settingsVm.dismissUpdate() },
                onDownload = { showUpdateDialog = false; settingsVm.installUpdate() },
            )
        }
    }
}

@Composable
private fun UserProfilePanel(
    user: SettingsUserDto,
    settings: SettingsState,
    settingsVm: SettingsViewModel,
) {
    var fullName by remember(user) { mutableStateOf(user.fullName) }
    var email by remember(user) { mutableStateOf(user.email) }
    var username by remember(user) { mutableStateOf(user.username) }
    var phone by remember(user) { mutableStateOf(user.phoneNumber.orEmpty()) }
    var currentPassword by remember(user) { mutableStateOf("") }
    var validationError by remember(user) { mutableStateOf<String?>(null) }
    val signInDetailsChanged = email.trim() != user.email || username.trim() != user.username

    Panel {
        SectionLabel("Account profile")
        Field("Full name", fullName, { fullName = it })
        Spacer(Modifier.height(12.dp))
        Field("Email", email, { email = it })
        Spacer(Modifier.height(12.dp))
        Field("Username", username, { username = it })
        Spacer(Modifier.height(12.dp))
        Field("Phone", phone, { phone = it })
        if (signInDetailsChanged) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                currentPassword,
                { currentPassword = it },
                label = { Text(L("Current password"), fontSize = MaterialTheme.typography.bodyMedium.fontSize) },
                supportingText = { Text(L("Required to change your email or username.")) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        Spacer(Modifier.height(14.dp))
        ErrorText(validationError ?: settings.userError)
        Action(
            "Save profile",
            {
                if (fullName.isBlank() || !email.contains('@') || username.isBlank()) {
                    validationError = "Enter your name, a valid email, and username."
                } else if (signInDetailsChanged && currentPassword.isEmpty()) {
                    validationError = "Enter your current password to change your email or username."
                } else {
                    validationError = null
                    settingsVm.saveUser(
                        UpdateUserProfileRequest(
                            fullName = fullName.trim(),
                            email = email.trim(),
                            username = username.trim(),
                            phoneNumber = phone.trim(),
                            currentPassword = currentPassword.takeIf { signInDetailsChanged },
                        )
                    )
                }
            },
            enabled = !settings.userSaving,
        )
    }
}

@Composable
private fun CompanyProfilePanel(
    company: CompanyProfileDto,
    settings: SettingsState,
    settingsVm: SettingsViewModel,
) {
    var name by remember(company) { mutableStateOf(company.companyName) }
    var email by remember(company) { mutableStateOf(company.email.orEmpty()) }
    var phone by remember(company) { mutableStateOf(company.phoneNumber.orEmpty()) }
    var address by remember(company) { mutableStateOf(company.address.orEmpty()) }
    var footer by remember(company) { mutableStateOf(company.invoiceFooter.orEmpty()) }
    var validationError by remember(company) { mutableStateOf<String?>(null) }
    var pickerError by remember(company.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val logoPicker = rememberFilePickerLauncher(
        type = FileKitType.File(listOf("png", "jpg", "jpeg", "webp")),
        onError = { error -> pickerError = "Could not open image picker: ${error.message}" },
        onResult = { file ->
            if (file != null) {
                pickerError = null
                scope.launch {
                    try {
                        require(file.size() <= 2L * 1024 * 1024) {
                            "Logo image must be 2 MB or smaller."
                        }
                        settingsVm.uploadCompanyLogo(companyLogoDataUri(file.name, file.readBytes()))
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        pickerError = error.message ?: "Could not read the selected logo."
                    }
                }
            }
        },
    )

    Panel {
        SectionLabel("Company profile")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Company logo")
                Text(
                    L(if (company.logo.isNullOrBlank()) "No company logo uploaded." else "Company logo uploaded."),
                    color = Muted,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                )
            }
            if (settings.logoBytes != null) {
                AsyncImage(
                    model = settings.logoBytes,
                    contentDescription = "Company logo",
                    modifier = Modifier.size(56.dp),
                )
            }
            OutlinedButton(
                onClick = {
                    pickerError = null
                    logoPicker.launch()
                },
                enabled = !settings.logoUploading,
            ) {
                if (settings.logoUploading) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Glyph(if (settings.logoBytes != null) "Edit" else "Upload")
                }
                Spacer(Modifier.width(8.dp))
                Text(L(if (settings.logoUploading) "Uploading…" else if (settings.logoBytes != null) "Edit logo" else "Upload logo"))
            }
        }
        ErrorText(pickerError ?: settings.logoError)
        Spacer(Modifier.height(12.dp))
        Field("Company name", name, { name = it })
        Spacer(Modifier.height(12.dp))
        Field("Email", email, { email = it })
        Spacer(Modifier.height(12.dp))
        Field("Phone", phone, { phone = it })
        Spacer(Modifier.height(12.dp))
        Field("Address", address, { address = it })
        Spacer(Modifier.height(12.dp))
        Field("Invoice footer", footer, { footer = it }, single = false)
        Spacer(Modifier.height(14.dp))
        ErrorText(validationError ?: settings.companyError)
        Action(
            "Save company",
            {
                if (name.isBlank()) {
                    validationError = "Enter your company name."
                } else {
                    validationError = null
                    settingsVm.saveCompany(
                        UpdateCompanyProfileRequest(
                            companyName = name.trim(),
                            email = email.trim().takeIf(String::isNotEmpty),
                            phoneNumber = phone.trim().takeIf(String::isNotEmpty),
                            address = address.trim().takeIf(String::isNotEmpty),
                            invoiceFooter = footer.trim().takeIf(String::isNotEmpty),
                        )
                    )
                }
            },
            enabled = !settings.companySaving,
        )
    }
}

@Composable
private fun FinanceSettingsPanel(
    finance: FinanceSettingsDto,
    settings: SettingsState,
    settingsVm: SettingsViewModel,
    role: String?,
) {
    val currencies = (finance.supportedCurrencies ?: listOf("USD", "LBP"))
        .filter { it in setOf("USD", "LBP") }
        .ifEmpty { listOf("USD", "LBP") }
    var baseCurrency by remember(finance) {
        mutableStateOf(finance.baseCurrency?.takeIf { it in currencies } ?: currencies.first())
    }
    var invoiceCurrency by remember(finance) {
        mutableStateOf(finance.defaultInvoiceCurrency?.takeIf { it in currencies } ?: currencies.first())
    }
    var timezone by remember(finance) { mutableStateOf(finance.timezone.orEmpty()) }
    var locale by remember(finance) { mutableStateOf(finance.locale.orEmpty()) }
    var allowNegativeStock by remember(finance) {
        mutableStateOf(finance.allowNegativeStock ?: false)
    }

    Panel {
        SectionLabel("Financial settings")
        SelectField(
            "Base currency",
            baseCurrency,
            currencies,
            { baseCurrency = currencies[it] },
        )
        Spacer(Modifier.height(12.dp))
        SelectField(
            "Default invoice currency",
            invoiceCurrency,
            currencies,
            { invoiceCurrency = currencies[it] },
        )
        Spacer(Modifier.height(12.dp))
        Field("Timezone", timezone, { timezone = it })
        Spacer(Modifier.height(12.dp))
        Field("Locale", locale, { locale = it })
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                L("Allow negative stock"),
                Modifier.weight(1f),
                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
            )
            Switch(
                allowNegativeStock,
                { allowNegativeStock = it },
                enabled = role == "OWNER" || role == "ADMIN",
            )
        }
        Text(
            L("Invoices and stock additions or deductions may take stock below zero. Existing negative balances must be replenished."),
            Modifier.padding(top = 4.dp),
            fontSize = MaterialTheme.typography.bodySmall.fontSize,
            color = Muted,
        )
        Spacer(Modifier.height(8.dp))
        ErrorText(settings.financeError)
        Action(
            "Save financial settings",
            {
                settingsVm.saveFinance(
                    UpdateFinanceSettingsRequest(
                        baseCurrency = baseCurrency,
                        defaultInvoiceCurrency = invoiceCurrency,
                        timezone = timezone.trim(),
                        locale = locale.trim(),
                        allowNegativeStock = allowNegativeStock,
                    )
                )
            },
            enabled = !settings.financeSaving && timezone.isNotBlank() && locale.isNotBlank(),
        )
    }
}
