package org.bayoumebytes.ledgerflow.features.customers.presentation.edit

import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.UpdateCustomerRequest
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CreateCustomerRequest
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CreateCustomerOpeningBalance

data class CreateCustomerState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val addressLine: String = "",
    val city: String = "",
    val includeOpeningBalance: Boolean = false,
    val openingAmount: String = "0.00",
    val openingCurrency: String = "USD",
    val openingDirection: String = "DEBIT",
    val effectiveDate: String = "",
    val reference: String = "",
    val openingNotes: String = "",
    val saving: Boolean = false,
    val error: String? = null,
) {
    fun toRequest() = CreateCustomerRequest(
        name.trim(), email.optional(), phone.trim(), addressLine.optional(), city.optional(),
        if (includeOpeningBalance) CreateCustomerOpeningBalance(
            openingAmount.trim(), openingCurrency, openingDirection,
            effectiveDate.optional(), reference.optional(), openingNotes.optional(),
        ) else null,
    )

    fun toUpdateRequest() = UpdateCustomerRequest(
        name.trim(), email.optional(), phone.trim(), addressLine.optional(), city.optional(),
    )

    fun validationError(): String? = when {
        name.isBlank() || name.length > 255 || phone.isBlank() || phone.length > 255 ||
            email.length > 255 || email.isNotBlank() && !email.trim().matches(Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) ->
            "Enter a name and phone; email is optional but must be valid when provided."
        addressLine.length > 255 || city.length > 255 -> "Address and city must be 255 characters or fewer."
        !includeOpeningBalance -> null
        !openingAmount.trim().matches(Regex("[0-9]{1,12}(\\.[0-9]{1,2})?")) -> "Enter a non-negative opening amount with up to two decimal places."
        openingCurrency !in listOf("USD", "LBP") || openingDirection !in listOf("DEBIT", "CREDIT") -> "Select a valid balance currency and direction."
        effectiveDate.isNotBlank() && !validOpeningDate(effectiveDate.trim()) -> "Enter a valid effective date or leave it blank."
        reference.length > 255 || openingNotes.length > 2000 -> "Reference must be at most 255 characters and notes at most 2000."
        else -> null
    }
}

private fun String.optional(): String? = trim().takeIf { it.isNotEmpty() }

private fun validOpeningDate(value: String): Boolean {
    if (!value.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))) return false
    val year = value.take(4).toInt()
    val month = value.substring(5, 7).toInt()
    val day = value.takeLast(2).toInt()
    val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
    val days = when (month) { 2 -> if (leap) 29 else 28; 4, 6, 9, 11 -> 30; in 1..12 -> 31; else -> 0 }
    return year > 0 && day in 1..days
}

internal fun CustomerDto.toEditState() = CreateCustomerState(
    name = name.orEmpty(), email = email.orEmpty(), phone = phone.orEmpty(),
    addressLine = addressLine.orEmpty(), city = city.orEmpty(),
)
