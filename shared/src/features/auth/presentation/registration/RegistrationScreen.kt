package org.bayoumebytes.ledgerflow.features.auth.presentation.registration

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.AppName
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.ErrorText
import org.bayoumebytes.ledgerflow.core.ui.Heading
import org.bayoumebytes.ledgerflow.core.ui.PrivacyPolicyLink
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import org.bayoumebytes.ledgerflow.features.settings.presentation.companyLogoDataUri

@Composable
fun RegistrationScreen(
    state: RegistrationState, model: RegistrationViewModel,
    submit: () -> Unit, leave: () -> Unit, arabic: Boolean, language: () -> Unit,
    existingAccount: Boolean = false,
    /** Offered to a signed-in user who has no company and so no Settings screen. */
    deleteAccount: (() -> Unit)? = null,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedLogoName by remember { mutableStateOf<String?>(null) }
    var logoError by remember { mutableStateOf<String?>(null) }
    val logoScope = rememberCoroutineScope()
    val logoPicker = rememberFilePickerLauncher(
        type = FileKitType.File(listOf("png", "jpg", "jpeg", "webp")),
    ) { file ->
        if (file != null) {
            logoScope.launch {
                try {
                    val dataUri = companyLogoDataUri(file.name, file.readBytes())
                    model.company(state.company.copy(logo = dataUri))
                    selectedLogoName = file.name
                    logoError = null
                } catch (e: Exception) {
                    logoError = e.message ?: "Could not read the selected logo."
                }
            }
        }
    }
    val locked = state.busy || state.phase in setOf(RegistrationPhase.SIGN_IN_REQUIRED, RegistrationPhase.COMPLETE)
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(AppName, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.weight(1f))
                TextButton(language) { Text(if (arabic) "English" else "العربية") }
            }
            Heading(
                when (state.phase) { RegistrationPhase.VERIFY_EMAIL -> "Verify your email"; else -> if (state.companyStep) "Set up your company" else "Create your account" },
                when (state.phase) {
                    RegistrationPhase.VERIFY_EMAIL -> L("Enter the six-digit code sent to") + " ${state.account.email}."
                    else -> if (state.companyStep) "A company is required to open your workspace. Only the company name is required."
                    else "Add your account details, then set up your company."
                }
            )
            if (!existingAccount) {
                Text(L(if (state.companyStep) "Step 2 of 2 · Company" else "Step 1 of 2 · Account"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (state.phase == RegistrationPhase.VERIFY_EMAIL) {
                OutlinedTextField(state.verificationCode, model::verificationCode, label = { Text(L("Email verification code")) }, singleLine = true,
                    enabled = !state.busy, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                TextButton(model::resendCode, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(L("Resend code")) }
            } else if (!state.companyStep) {
                val form = state.account
                RegistrationField("First name", form.firstName, !locked) { model.account(form.copy(firstName = it)) }
                RegistrationField("Last name", form.lastName, !locked) { model.account(form.copy(lastName = it)) }
                RegistrationField("Email", form.email, !locked, KeyboardType.Email) { model.account(form.copy(email = it)) }
                RegistrationField("Username", form.username, !locked) { model.account(form.copy(username = it)) }
                RegistrationField("Phone number (optional)", form.phoneNumber, !locked, KeyboardType.Phone) { model.account(form.copy(phoneNumber = it)) }
                OutlinedTextField(
                    value = form.password, onValueChange = { model.account(form.copy(password = it)) },
                    label = { Text(L("Password")) }, singleLine = true, enabled = !locked, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton({ passwordVisible = !passwordVisible }) { Text(L(if (passwordVisible) "Hide" else "Show")) } },
                )
                OutlinedTextField(
                    value = form.confirmation, onValueChange = { model.account(form.copy(confirmation = it)) },
                    label = { Text(L("Confirm password")) }, singleLine = true, enabled = !locked, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation(),
                )
            } else {
                val form = state.company
                RegistrationField("Company name", form.name, !locked) { model.company(form.copy(name = it)) }
                Text(L("Optional company details"), style = MaterialTheme.typography.titleSmall)
                RegistrationField("Company email", form.email, !locked, KeyboardType.Email) { model.company(form.copy(email = it)) }
                RegistrationField("Company phone", form.phone, !locked, KeyboardType.Phone) { model.company(form.copy(phone = it)) }
                RegistrationField("Company address", form.address, !locked, singleLine = false) { model.company(form.copy(address = it)) }
                OutlinedButton(onClick = { logoPicker.launch() }, enabled = !locked, modifier = Modifier.fillMaxWidth()) {
                    Text(selectedLogoName ?: if (form.logo.isBlank()) "Upload company logo" else "Change company logo")
                }
                ErrorText(logoError)
                RegistrationField("Additional details", form.details, !locked, singleLine = false) { model.company(form.copy(details = it)) }
                RegistrationField("Invoice footer", form.footer, !locked, singleLine = false) { model.company(form.copy(footer = it)) }
            }
            ErrorText(state.error)
            if (state.phase == RegistrationPhase.SIGN_IN_REQUIRED) {
                Button(leave, modifier = Modifier.fillMaxWidth()) { Text(L("Sign in to finish setup")) }
            } else {
                Button(
                    { when (state.phase) { RegistrationPhase.VERIFY_EMAIL -> model.verifyAndContinue { }; else -> submit() } },
                    enabled = !state.busy && state.phase != RegistrationPhase.COMPLETE, modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.busy) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(L(when {
                        state.busy && state.phase == RegistrationPhase.REGISTERING -> "Creating account…"
                        state.busy && state.phase == RegistrationPhase.SIGNING_IN -> "Signing in…"
                        state.busy && state.phase == RegistrationPhase.VERIFY_EMAIL -> "Verifying…"
                        state.busy -> "Setting up company…"
                        state.phase == RegistrationPhase.VERIFY_EMAIL -> "Verify email"
                        state.phase == RegistrationPhase.CHECK_COMPANY -> "Retry company setup"
                        !state.companyStep -> "Next"
                        existingAccount -> "Create company"
                        else -> "Create account and company"
                    }))
                }
                if (state.companyStep && state.phase == RegistrationPhase.EDITING) {
                    TextButton(model::back, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(L("Back to account details")) }
                }
                TextButton(leave, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                    Text(L(if (existingAccount) "Sign out" else "Back to sign in"))
                }
                if (deleteAccount != null) {
                    TextButton(deleteAccount, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(L("Delete account"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            PrivacyPolicyLink(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun RegistrationField(label: String, value: String, enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, change: (String) -> Unit) {
    OutlinedTextField(value, change, label = { Text(L(label)) }, enabled = enabled, singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        minLines = if (singleLine) 1 else 2)
}
