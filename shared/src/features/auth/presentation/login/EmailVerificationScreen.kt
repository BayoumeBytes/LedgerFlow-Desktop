package org.bayoumebytes.ledgerflow.features.auth.presentation.login

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.ErrorText
import org.bayoumebytes.ledgerflow.core.ui.Heading


@Composable
fun EmailVerificationScreen(
    maskedEmail: String?, initialEmail: String, busy: Boolean, error: String?,
    verify: (String, String) -> Unit, resend: (String) -> Unit, cancel: () -> Unit,
) {
    var email by remember { mutableStateOf(initialEmail) }
    var code by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Heading("Verify your email", maskedEmail?.let { L("Enter the six-digit code sent to") + " $it." }
            ?: "Enter the email address for this account and the six-digit code.")
        OutlinedTextField(
            email,
            { email = it },
            label = { Text(L("Email or username")) },
            enabled = !busy,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        OutlinedTextField(
            code,
            { code = it.filter(Char::isDigit).take(6) },
            label = { Text(L("Verification code")) },
            enabled = !busy,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        ErrorText(error)
        Button(
            { verify(email, code) },
            enabled = !busy && email.isNotBlank() && code.length == 6,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator(
                Modifier.size(18.dp),
                strokeWidth = 2.dp
            ) else Text(L("Verify and continue"))
        }
        TextButton({ resend(email) }, enabled = !busy && email.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(
                L("Resend code")
            )
        }
        TextButton(cancel, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(L("Back to sign in")) }
    }
}
