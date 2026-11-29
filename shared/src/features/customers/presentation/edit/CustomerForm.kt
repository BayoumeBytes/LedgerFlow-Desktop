package org.bayoumebytes.ledgerflow.features.customers.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.CustomerForm(customer: Customer?, save: (Customer) -> Unit) {
    var name by remember { mutableStateOf(customer?.name ?: "") };
    var email by remember { mutableStateOf(customer?.email ?: "") };
    var phone by remember { mutableStateOf(customer?.phone ?: "") };
    var address by remember { mutableStateOf(customer?.address ?: "") };
    var opening by remember { mutableStateOf(moneyInput(customer?.opening ?: 0)) };
    var error by remember { mutableStateOf<String?>(null) }
    Field("Customer name", name, { name = it }); Field("Email", email, { email = it }); Field(
        "Phone",
        phone,
        { phone = it }); Field("Address", address, { address = it }, single = false); Field(
        "Opening balance · USD",
        opening,
        { opening = it }); Text(
        L("Opening balance is a demo amount owed before recorded invoices."),
        fontSize = 11.sp,
        color = Muted
    ); ErrorText(error)
    Action("Save customer",
        {
            val amount =
                parseMoney(opening); if (name.isBlank() || !email.matches(Regex("[^@ ]+@[^@ ]+\\.[^@ ]+")) || phone.isBlank() || amount == null) {
            error = "Enter a name, valid email, phone and opening balance."
        } else save(Customer(customer?.id ?: 0, name.trim(), email.trim(), phone.trim(), address.trim(), amount))
        })
}
