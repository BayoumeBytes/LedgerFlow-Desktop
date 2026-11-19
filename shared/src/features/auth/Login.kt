package org.example.ktckmp.features.auth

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.example.ktckmp.app.L
import org.example.ktckmp.core.ui.*

@Composable fun Login(onEnter: () -> Unit, arabic: Boolean, language: ()->Unit) {
    var email by rememberSaveable { mutableStateOf("") };var password by rememberSaveable {mutableStateOf("")};var visible by remember {mutableStateOf(false)};var busy by remember {mutableStateOf(false)};var error by remember {mutableStateOf<String?>(null)};val scope=rememberCoroutineScope()
    fun submit(demo: Boolean) { if(busy)return;if(!demo && (email!="demo@ledgerdesk.app" || password!="demo1234")) {error="Use the displayed demo credentials.";return};busy=true;scope.launch {delay(450);busy=false;onEnter()} }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),contentAlignment=Alignment.Center) {
        Column(Modifier.widthIn(max=440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {Surface(color=Teal,shape=androidx.compose.foundation.shape.RoundedCornerShape(10.dp)){Glyph("Invoices",Modifier.padding(10.dp).size(26.dp),androidx.compose.ui.graphics.Color.White)};Text("LedgerDesk",fontSize=26.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));TextButton(language){Text(if(arabic) "English" else "العربية")} }
            Spacer(Modifier.height(12.dp));Heading("Welcome to your workspace", "A clear view of your business, all in one place.")
            Field("Email",email,{email=it});OutlinedTextField(password,{password=it},label={Text(L("Password"))},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),keyboardActions=KeyboardActions(onDone={submit(false)}),visualTransformation=if(visible)VisualTransformation.None else PasswordVisualTransformation(),trailingIcon={TextButton({visible=!visible}){Text(L(if(visible) "Hide" else "Show"),fontSize=11.sp)}})
            ErrorText(error)
            Button({submit(false)},enabled=!busy,modifier=Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(8.dp)){if(busy)CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp) else Text(L("Sign in to demo"))}
            Panel {Text(L("YOUR DEMO WORKSPACE"),fontSize=10.sp,color=Teal,fontWeight=FontWeight.Bold);Text("demo@ledgerdesk.app  /  demo1234",Modifier.padding(vertical=12.dp),fontSize=12.sp);Text(L("Local authentication only. All changes reset when the app restarts."),fontSize=12.sp,color=Muted);TextButton({submit(true)},enabled=!busy){Text(L("Enter demo"));Spacer(Modifier.width(8.dp));Glyph("Arrow")} }
            Text(L("Fictional data. No real accounts or payments."),color=Muted,fontSize=11.sp)
        }
    }
}
