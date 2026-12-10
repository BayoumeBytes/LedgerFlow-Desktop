package org.bayoumebytes.ledgerflow.features.expenses.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.core.model.currentDateUtc
import org.bayoumebytes.ledgerflow.core.model.isValidDate
import org.bayoumebytes.ledgerflow.core.model.parseMoney
import org.bayoumebytes.ledgerflow.core.model.moneyInput
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.expenses.data.dto.CreateExpenseRequest
import kotlin.random.Random

@Composable
internal fun ColumnScope.ExpenseForm(
    busy: Boolean,
    error: String?,
    save: (CreateExpenseRequest, String) -> Unit,
) {
    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(currentDateUtc()) }
    var method by remember { mutableStateOf("Cash") }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val operationId = remember { List(32) { Random.nextInt(16).toString(16) }.joinToString("") }

    Field("Category", category, { category = it })
    Field("Amount · USD", amount, { amount = it })
    Field("Date · YYYY-MM-DD", date, { date = it })
    val methods = listOf("Cash", "Bank transfer", "Card", "Other")
    val apiMethods = listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")
    SelectField("Method", method, methods, { method = methods[it] })
    Field("Reference", reference, { reference = it })
    Field("Notes", notes, { notes = it }, single = false)
    ErrorText(error ?: validationError)
    Action("Save expense", {
        val cents = parseMoney(amount)
        if (category.isBlank() || cents == null || cents <= 0 || !isValidDate(date) || date > currentDateUtc()) {
            validationError = "Enter a category, positive amount and valid date."
            return@Action
        }
        validationError = null
        save(
            CreateExpenseRequest(
                category = category.trim(),
                amount = moneyInput(cents),
                currency = "USD",
                date = date,
                paymentMethod = apiMethods[methods.indexOf(method)],
                reference = reference.trim().ifBlank { null },
                notes = notes.trim().ifBlank { null },
            ),
            operationId,
        )
    }, enabled = !busy)
}
