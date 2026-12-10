package org.bayoumebytes.ledgerflow.core.model

// Money is always USD cents. Percentage calculations round half up to the nearest cent.
fun money(cents: Long): String {
    val n = kotlin.math.abs(cents)
    val whole = (n / 100).toString().reversed().chunked(3).joinToString(",").reversed()
    return (if (cents < 0) "−" else "") + "$" + whole + "." + (n % 100).toString().padStart(2, '0')
}

fun parseMoney(text: String): Long? {
    if (!text.matches(Regex("[0-9]{1,8}(\\.[0-9]{1,2})?"))) return null
    val parts = text.split('.')
    return parts[0].toLong() * 100 + (parts.getOrNull(1) ?: "").padEnd(2, '0').toLong()
}

fun moneyInput(cents: Long) = "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"
