package org.bayoumebytes.ledgerflow.features.expenses.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class ExpensePageDto(
    val data: List<ExpenseDto>,
    val pagination: PaginationDto,
)

@Serializable
data class ExpenseDto(
    val id: String,
    val category: String? = null,
    val amount: String,
    val currency: String,
    val date: String? = null,
    val paymentMethod: String? = null,
    val reference: String? = null,
    val notes: String? = null,
    val usdToLbpRate: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class CreateExpenseRequest(
    val category: String,
    val amount: String,
    val currency: String,
    val date: String,
    val paymentMethod: String,
    val reference: String? = null,
    val notes: String? = null,
)
