package org.bayoumebytes.ledgerflow.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonUnquotedLiteral
import kotlinx.serialization.json.jsonPrimitive

/**
 * Exact decimal quantity, held as a canonical string and sent as a raw JSON number.
 * Quantities have up to six decimals on the server, so neither Long nor Double fits.
 */
@Serializable(with = DecimalNumberSerializer::class)
class DecimalNumber private constructor(private val text: String) : Comparable<DecimalNumber> {
    val isZero: Boolean get() = text == "0"
    val isNegative: Boolean get() = text.startsWith('-')
    val isPositive: Boolean get() = !isZero && !isNegative
    val decimalPlaces: Int get() = text.substringAfter('.', "").length

    operator fun plus(other: DecimalNumber) = DecimalNumber(canonical(addDecimalStrings(text, other.text)))
    operator fun unaryMinus() = when {
        isZero -> this
        isNegative -> DecimalNumber(text.drop(1))
        else -> DecimalNumber("-$text")
    }
    operator fun minus(other: DecimalNumber) = this + -other

    override fun compareTo(other: DecimalNumber): Int {
        val difference = this - other
        return if (difference.isZero) 0 else if (difference.isNegative) -1 else 1
    }

    override fun equals(other: Any?) = other is DecimalNumber && other.text == text
    override fun hashCode() = text.hashCode()
    override fun toString() = text

    companion object {
        private val Plain = Regex("[+-]?[0-9]+(\\.[0-9]+)?")
        val Zero = DecimalNumber("0")

        /** Parses plain decimal input such as "10", "-2" or "0.5"; exponents are rejected. */
        fun parse(input: String): DecimalNumber? =
            input.trim().takeIf(Plain::matches)?.let { DecimalNumber(canonical(it)) }

        fun of(input: String): DecimalNumber = requireNotNull(parse(input)) { "Not a decimal number: $input" }
        fun of(value: Long) = DecimalNumber(value.toString())

        private fun canonical(value: String): String {
            val unsigned = value.removePrefix("-").removePrefix("+")
            val whole = unsigned.substringBefore('.').trimStart('0').ifEmpty { "0" }
            val fraction = unsigned.substringAfter('.', "").trimEnd('0')
            val magnitude = if (fraction.isEmpty()) whole else "$whole.$fraction"
            return if (value.startsWith('-') && magnitude != "0") "-$magnitude" else magnitude
        }
    }
}

object DecimalNumberSerializer : KSerializer<DecimalNumber> {
    override val descriptor = PrimitiveSerialDescriptor("DecimalNumber", PrimitiveKind.STRING)

    @OptIn(ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: DecimalNumber) {
        if (encoder is JsonEncoder) encoder.encodeJsonElement(JsonUnquotedLiteral(value.toString()))
        else encoder.encodeString(value.toString())
    }

    override fun deserialize(decoder: Decoder): DecimalNumber {
        // Read the literal text so that no precision is lost through Double.
        val literal = if (decoder is JsonDecoder) decoder.decodeJsonElement().jsonPrimitive.content else decoder.decodeString()
        return DecimalNumber.parse(literal) ?: DecimalNumber.parse(expandExponent(literal))
            ?: throw SerializationException("Not a decimal number: $literal")
    }

    /** Turns "1.5e-7" into "0.00000015"; returns the input unchanged if it is not in that form. */
    private fun expandExponent(literal: String): String {
        val match = Regex("(-?)([0-9]+)(?:\\.([0-9]+))?[eE]([+-]?[0-9]{1,3})").matchEntire(literal) ?: return literal
        val (sign, whole, fraction, exponent) = match.destructured
        val digits = whole + fraction
        val point = whole.length + exponent.toInt()
        return sign + when {
            point <= 0 -> "0." + "0".repeat(-point) + digits
            point >= digits.length -> digits + "0".repeat(point - digits.length)
            else -> digits.substring(0, point) + "." + digits.substring(point)
        }
    }
}
