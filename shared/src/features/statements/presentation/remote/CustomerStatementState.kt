package org.example.ktckmp.features.statements.presentation.remote

import org.example.ktckmp.features.statements.data.dto.CustomerStatementDto
import kotlin.time.Instant

data class CustomerStatementState(
    val from: String,
    val to: String,
    val page: Int = 1,
    val cutoff: String? = null,
    val loading: Boolean = true,
    val report: CustomerStatementDto? = null,
    val error: String? = null,
)

internal fun validStatementRange(from: String, to: String): Boolean {
    fun validDate(value: String): Boolean {
        if (!value.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")) || value.startsWith("0000")) return false
        return runCatching { Instant.parse(value + "T00:00:00Z").toString().substringBefore('T') == value }.getOrDefault(false)
    }
    return validDate(from) && validDate(to) && from <= to
}
