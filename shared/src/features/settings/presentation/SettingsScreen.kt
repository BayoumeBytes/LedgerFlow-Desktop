package org.bayoumebytes.ledgerflow.features.settings.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.demo.DemoStore
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable fun SettingsScreen(s: DemoState,store: DemoStore,logout: ()->Unit,simulate: ()->Unit) {
    var name by remember{mutableStateOf(s.company.name)};var email by remember{mutableStateOf(s.company.email)};var phone by remember{mutableStateOf(s.company.phone)};var address by remember{mutableStateOf(s.company.address)};var footer by remember{mutableStateOf(s.company.footer)};var error by remember{mutableStateOf<String?>(null)};var saved by remember{mutableStateOf(false)}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(if(LocalCompact.current)18.dp else 30.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
        item {Heading("Settings","Make this workspace feel like your business.")}
        item {Panel {SectionLabel("Company profile");Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(8.dp),color=Teal){Glyph("Invoices",Modifier.padding(16.dp).size(25.dp),androidx.compose.ui.graphics.Color.White)};Text(L("Bundled company mark · demo placeholder"),fontSize=11.sp,color=Muted)};Spacer(Modifier.height(16.dp));Field("Company name",name,{name=it;saved=false});Spacer(Modifier.height(12.dp));Field("Email",email,{email=it});Spacer(Modifier.height(12.dp));Field("Phone",phone,{phone=it});Spacer(Modifier.height(12.dp));Field("Address",address,{address=it});Spacer(Modifier.height(12.dp));Field("Invoice footer",footer,{footer=it},single=false);Spacer(Modifier.height(14.dp));ErrorText(error);Action("Save company",{if(name.isBlank()||!email.contains('@'))error="Enter a company name and valid email." else {store.company(Company(name,email,phone,address,footer));saved=true;error=null}});if(saved)Text(L("Company profile saved for this session."),color=Teal,fontSize=11.sp)} }
        item {Panel {SectionLabel("Appearance & language");SelectField("Language",if(s.arabic)"العربية" else "English",listOf("English","العربية"),{store.preferences(arabic=it==1)});Spacer(Modifier.height(12.dp));SelectField("Theme",s.theme.name,ThemeChoice.entries.map{it.name},{store.preferences(theme=ThemeChoice.entries[it])});Spacer(Modifier.height(12.dp));InfoRow("Currency","USD · $1,234.56");Text(L("All demo records use USD. No exchange rates or mixed-currency totals."),fontSize=11.sp,color=Muted)} }
        item {Panel {SectionLabel("Demo users & roles");SelectField("Switch local role",s.role.name,DemoRole.entries.map{it.name},{store.preferences(role=DemoRole.entries[it])});DataTable(listOf("Demo user","Role"),listOf(listOf("Nadine Khoury","Owner"),listOf("Karim Haddad","Accountant"),listOf("Maya Saad","Salesperson")),{store.preferences(role=DemoRole.entries[it])});Text(L("Salesperson hides expenses, reports and settings, and cannot void invoices. Real permissions require backend enforcement."),fontSize=11.sp,color=Muted);Text(L("Switch roles from the demo help panel on any page."),fontSize=11.sp,color=Muted)} }
        item {Panel {SectionLabel("Demo sync");Text(L("Simulates a local payment or stock replenishment. No connection is opened and no other device is contacted."),fontSize=12.sp,color=Muted);Spacer(Modifier.height(16.dp));Action("Simulate update from another device",simulate,false);InfoRow("Local update count",s.syncRevision.toString());Text(L("All records live in memory and reset when the application restarts. Authentication, permissions and sync are demonstrations only."),fontSize=11.sp,color=Muted);TextButton(logout){Text(L("Log out"))}} }
    }
}
