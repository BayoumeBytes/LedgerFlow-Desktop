package org.bayoumebytes.ledgerflow.core.model

import kotlin.time.Instant

internal fun validDateRange(from: String, to: String): Boolean {
    fun validDate(value: String): Boolean {
        if (!value.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")) || value.startsWith("0000")) return false
        return runCatching { Instant.parse(value + "T00:00:00Z").toString().substringBefore('T') == value }.getOrDefault(false)
    }
    return validDate(from) && validDate(to) && from <= to
}
