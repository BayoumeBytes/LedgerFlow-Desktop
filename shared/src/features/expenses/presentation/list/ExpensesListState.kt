package org.bayoumebytes.ledgerflow.features.expenses.presentation.list

import org.bayoumebytes.ledgerflow.features.expenses.data.dto.ExpensePageDto

data class ExpensesListState(
    val from: String,
    val to: String,
    val method: String = "",
    val category: String = "",
    val page: Int = 1,
    val loading: Boolean = true,
    val result: ExpensePageDto? = null,
    val error: String? = null,
)
