package org.bayoumebytes.ledgerflow.features.expenses.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.ExpenseForm(expense: Expense?, save: (Expense) -> Unit) {
    var category by remember { mutableStateOf(expense?.category ?: "Office supplies") };
    var amount by remember { mutableStateOf(expense?.let { moneyInput(it.amount) } ?: "") };
    var date by remember { mutableStateOf(expense?.date ?: DemoDate.Today) };
    var method by remember { mutableStateOf(expense?.method ?: "Cash") };
    var reference by remember { mutableStateOf(expense?.reference ?: "") };
    var notes by remember { mutableStateOf(expense?.notes ?: "") };
    var error by remember { mutableStateOf<String?>(null) }
    Field("Category", category, { category = it }); Field(
        "Amount · USD",
        amount,
        { amount = it }); Field("Date · YYYY-MM-DD", date, { date = it });
    val methods = listOf("Cash", "Bank transfer", "Card"); SelectField(
        "Method",
        method,
        methods,
        { method = methods[it] }); Field("Reference", reference, { reference = it }); Field(
        "Notes",
        notes,
        { notes = it },
        single = false
    ); ErrorText(error); Action("Save expense",
        {
            val a =
                parseMoney(amount); if (category.isBlank() || a == null || a <= 0 || !DemoDate.valid(date) || date > DemoDate.Today) error =
            "Enter a category, positive amount and valid date." else save(
            Expense(
                expense?.id ?: 0,
                category.trim(),
                a,
                date,
                method,
                reference.trim(),
                notes.trim()
            )
        )
        })
}
