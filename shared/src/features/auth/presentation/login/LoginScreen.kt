package org.bayoumebytes.ledgerflow.features.auth.presentation.login

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.app.AppName
import org.bayoumebytes.ledgerflow.core.ui.*
import org.jetbrains.compose.resources.painterResource
import org.bayoumebytes.ledgerflow.resources.*

@Composable
fun LoginScreen(
    onSignIn: (String, String) -> Unit,
    busy: Boolean,
    error: String?,
    arabic: Boolean,
    language: () -> Unit,
    onRegister: () -> Unit = {},
) {

    var identifier by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    fun submit() {
        if (!busy) onSignIn(identifier.trim(), password)
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(Res.drawable.app_logo),
                    contentDescription = AppName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)),
                ); Text(
                AppName,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            ); Spacer(Modifier.weight(1f)); TextButton(language) { Text(if (arabic) "English" else "العربية") }
            }
            Spacer(Modifier.height(12.dp)); Heading(
            "Welcome to your workspace",
            "A clear view of your business, all in one place."
        )
            Field("Username or email", identifier, { identifier = it }); OutlinedTextField(
            password,
            { password = it },
            label = { Text(L("Password")) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton({ visible = !visible }) {
                    Text(
                        L(if (visible) "Hide" else "Show"),
                        fontSize = MaterialTheme.typography.bodySmall.fontSize
                    )
                }
            })
            ErrorText(error)
            Button(
                { submit() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            ) {
                if (busy) CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp
                ) else Text(L("Sign in"))
            }

            TextButton(onRegister, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(L("Create an account"))
            }
            PrivacyPolicyLink(Modifier.fillMaxWidth())
        }
    }
}
