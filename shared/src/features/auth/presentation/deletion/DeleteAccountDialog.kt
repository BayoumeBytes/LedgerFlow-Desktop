package org.bayoumebytes.ledgerflow.features.auth.presentation.deletion

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.ErrorText
import org.bayoumebytes.ledgerflow.core.ui.FormDialog

@Composable
fun DeleteAccountDialog(state: DeleteAccountState, model: DeleteAccountViewModel, close: () -> Unit) {
    var password by remember(state.otherMemberCount, state.uncertain) { mutableStateOf("") }
    FormDialog(
        title = "Delete account",
        close = {
            model.dismiss()
            close()
        },
        dismissEnabled = !state.busy,
    ) {
        Text(L("Deleting your account is permanent. It cannot be undone."))
        val others = state.otherMemberCount
        when {
            state.uncertain -> {
                ErrorText(state.error)
                DestructiveButton("Check again", !state.busy, model::checkStatus)
            }

            others != null -> {
                Text(L("You own a company. Your company and all of its data will be permanently deleted."))
                Text(L("Other people who will lose access") + ": $others", style = MaterialTheme.typography.titleMedium)
                ErrorText(state.error)
                DestructiveButton("Delete account and company", !state.busy, model::confirmCompanyDeletion)
            }

            else -> {
                OutlinedTextField(
                    password,
                    { password = it },
                    label = { Text(L("Password")) },
                    singleLine = true,
                    enabled = !state.busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation(),
                )
                ErrorText(state.error)
                DestructiveButton("Delete account", !state.busy && password.isNotEmpty()) { model.submit(password) }
            }
        }
        if (state.busy) CircularProgressIndicator()
    }
}

@Composable
private fun DestructiveButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ),
    ) { Text(L(text)) }
}
