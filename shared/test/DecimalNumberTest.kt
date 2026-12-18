package org.bayoumebytes.ledgerflow.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.*

class DecimalNumberTest {
    @Serializable
    private data class Holder(val quantity: DecimalNumber, val threshold: DecimalNumber? = null)

    @Test
    fun rawJsonNumbersRoundTripWithoutPrecisionLoss() {
        listOf("10.5", "0.000001", "-3", "9007199254.740991", "0").forEach { literal ->
            val json = """{"quantity":$literal}"""
            val decoded = Json.decodeFromString<Holder>(json)
            assertEquals(literal, decoded.quantity.toString())
            assertEquals(json, Json.encodeToString(decoded))
        }
    }

    @Test
    fun wireVariantsDecodeToOneCanonicalValue() {
        assertEquals("2", Json.decodeFromString<Holder>("""{"quantity":"2.000000"}""").quantity.toString())
        assertEquals("1", Json.decodeFromString<Holder>("""{"quantity":1.0}""").quantity.toString())
        assertEquals("0.0000001", Json.decodeFromString<Holder>("""{"quantity":1e-7}""").quantity.toString())
        assertEquals(DecimalNumber.Zero, DecimalNumber.of("-0.000"))
        assertNull(Json.decodeFromString<Holder>("""{"quantity":1,"threshold":null}""").threshold)
    }

    @Test
    fun arithmeticAndOrderingAreExact() {
        assertEquals(DecimalNumber.of("0.3"), DecimalNumber.of("0.1") + DecimalNumber.of("0.2"))
        assertEquals(DecimalNumber.of("-0.000001"), DecimalNumber.of("1") - DecimalNumber.of("1.000001"))
        assertTrue(DecimalNumber.of("9007199254740991.000001") > DecimalNumber.of(9_007_199_254_740_991L))
        assertTrue(DecimalNumber.of("-2") < DecimalNumber.of("-1.5"))
        assertNull(DecimalNumber.parse("1e3"))
        assertNull(DecimalNumber.parse("1."))
        assertNull(DecimalNumber.parse("abc"))
        assertEquals("5", DecimalNumber.of("+5").toString())
    }
}
