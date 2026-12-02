package org.bayoumebytes.ledgerflow.features.reports.presentation

internal fun isPositiveDecimal(value: String?): Boolean {
    val parsed = value?.trim()?.toDecimalParts() ?: return false
    return parsed.negative.not() && parsed.digits.any { it != '0' }
}

internal fun addDecimalStrings(left: String, right: String): String {
    val a = left.toDecimalParts() ?: return right
    val b = right.toDecimalParts() ?: return left
    val scale = maxOf(a.scale, b.scale)
    val aDigits = a.digits + "0".repeat(scale - a.scale)
    val bDigits = b.digits + "0".repeat(scale - b.scale)
    val negative: Boolean
    val sum: String
    if (a.negative == b.negative) {
        negative = a.negative
        sum = addMagnitudes(aDigits, bDigits)
    } else {
        val comparison = compareMagnitudes(aDigits, bDigits)
        if (comparison == 0) return "0"
        negative = if (comparison > 0) a.negative else b.negative
        sum = if (comparison > 0) subtractMagnitudes(aDigits, bDigits) else subtractMagnitudes(bDigits, aDigits)
    }
    val padded = sum.padStart(scale + 1, '0')
    val formatted = if (scale == 0) padded else {
        val whole = padded.dropLast(scale)
        val fraction = padded.takeLast(scale).trimEnd('0')
        if (fraction.isEmpty()) whole else "$whole.$fraction"
    }
    val nonZero = formatted.any { it in '1'..'9' }
    return (if (negative && nonZero) "-" else "") + formatted
}

private data class DecimalParts(val negative: Boolean, val digits: String, val scale: Int)

private fun String.toDecimalParts(): DecimalParts? {
    val value = trim()
    if (value.isEmpty()) return null
    val negative = value.startsWith('-')
    val unsigned = value.removePrefix("-").removePrefix("+")
    val pieces = unsigned.split('.')
    if (pieces.size > 2 || pieces.any { part -> part.any { it !in '0'..'9' } }) return null
    val whole = pieces[0].ifEmpty { "0" }
    val fraction = pieces.getOrNull(1).orEmpty()
    if (whole.isEmpty() || (pieces.size == 2 && fraction.isEmpty())) return null
    val digits = (whole + fraction).trimStart('0').ifEmpty { "0" }
    return DecimalParts(negative, digits, fraction.length)
}

private fun compareMagnitudes(left: String, right: String): Int {
    val a = left.trimStart('0').ifEmpty { "0" }
    val b = right.trimStart('0').ifEmpty { "0" }
    if (a.length != b.length) return a.length.compareTo(b.length)
    return a.compareTo(b)
}

private fun addMagnitudes(left: String, right: String): String {
    val width = maxOf(left.length, right.length)
    val a = left.padStart(width, '0')
    val b = right.padStart(width, '0')
    val result = CharArray(width + 1)
    var carry = 0
    for (index in width - 1 downTo 0) {
        val value = (a[index] - '0') + (b[index] - '0') + carry
        result[index + 1] = ('0'.code + value % 10).toChar()
        carry = value / 10
    }
    result[0] = ('0'.code + carry).toChar()
    return result.concatToString().trimStart('0').ifEmpty { "0" }
}

/** left must be greater than or equal to right. */
private fun subtractMagnitudes(left: String, right: String): String {
    val width = maxOf(left.length, right.length)
    val a = left.padStart(width, '0')
    val b = right.padStart(width, '0')
    val result = CharArray(width)
    var borrow = 0
    for (index in width - 1 downTo 0) {
        var value = (a[index] - '0') - borrow - (b[index] - '0')
        borrow = if (value < 0) 1 else 0
        if (value < 0) value += 10
        result[index] = ('0'.code + value).toChar()
    }
    return result.concatToString().trimStart('0').ifEmpty { "0" }
}
