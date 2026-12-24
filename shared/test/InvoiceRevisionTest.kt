package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import kotlin.test.*

class InvoiceRevisionTest {
    private val invoice = Json { ignoreUnknownKeys = true }.decodeFromString<InvoiceDetailDto>("""
        {"id":"inv-1","currency":"USD","version":2,"totals":{},
         "replacedBy":null,"revisionOf":{"id":"inv-0","invoiceNumber":"INV-1"},
         "items":[
          {"id":"l1","productId":"p1","variantId":"v1","colorCode":"RAL1","colorName":"Red","description":"Paint","unit":"can",
           "quantity":"1","unitPrice":"50.00","discountPercent":null,"discountAmount":"5.00","taxPercent":"11",
           "subtotal":"50.00","total":"49.95","amount":"50.00","position":0},
          {"id":"l2","productId":null,"description":"Delivery","unit":"","quantity":"1","unitPrice":"10.00",
           "discountPercent":"10","discountAmount":"1.00","taxPercent":"0","position":1},
          {"id":"l3","productId":"p3","quantity":"3","unitPrice":"2.00","discountPercent":null,"discountAmount":"0.00","position":2}
         ]}
    """.trimIndent())

    private val loaded = invoice.revisionLines().map { it.jsonObject }
    private fun items(lines: List<Pair<JsonObject, JsonObject>> = loaded.map { it to it }) =
        revisionRequest("Wrong quantity", lines, "", "")["items"]!!.jsonArray.map { it.jsonObject }

    private fun JsonObject.with(vararg values: Pair<String, String>) =
        JsonObject(this + values.map { it.first to JsonPrimitive(it.second) })

    @Test
    fun loadedLinesKeepPricesAndSendOneDiscountAndNoComputedFields() {
        val (colored, manual, plain) = items()
        assertEquals(setOf("productId", "variantId", "description", "unit", "quantity", "unitPrice", "fixedDiscountAmount", "taxPercent"), colored.keys)
        assertEquals("5.00", colored.text("fixedDiscountAmount"))
        assertEquals(setOf("description", "quantity", "unitPrice", "discountPercent", "taxPercent"), manual.keys)
        assertEquals(setOf("productId", "quantity", "unitPrice"), plain.keys)
    }

    @Test
    fun aChangedColorReplacesTheVariant() {
        val item = items(listOf(loaded[0].with("colorCode" to "RAL2") to loaded[0])).single()
        assertEquals("RAL2", item.text("colorCode"))
        assertFalse("variantId" in item)
    }

    @Test
    fun onlyLinesAddedWhileRevisingCreateProducts() {
        val added = buildJsonObject {
            put(NEW_LINE, "true"); put("description", "Brush"); put("quantity", "1"); put("unitPrice", "3")
        }
        val item = items(listOf(added to added)).single()
        assertEquals(JsonPrimitive(true), item["createProduct"])
        assertFalse(NEW_LINE in item)
        assertTrue(items().none { "createProduct" in it })
    }

    @Test
    fun blankNotesAreClearedAndABlankDueDateIsOmitted() {
        val body = revisionRequest("  Wrong quantity ", emptyList(), "", " ")
        assertEquals(JsonNull, body["notes"])
        assertFalse("dueDate" in body)
        assertEquals("Wrong quantity", body.text("reason"))
    }

    private fun discounted(discount: String, isPercent: Boolean = false, currency: String = "USD", lines: List<JsonObject> = loaded) =
        applyInvoiceDiscount(lines, discount, isPercent, currency)

    @Test
    fun anInvoicePercentReplacesEveryLineDiscount() {
        val lines = assertNotNull(discounted("7.5", isPercent = true))
        assertTrue(lines.all { it.text("discountPercent") == "7.5" && "fixedDiscountAmount" !in it })
    }

    @Test
    fun anInvoiceAmountIsSharedExactlyBetweenTheLines() {
        // Subtotals are 50, 10 and 6.
        val lines = assertNotNull(discounted("10"))
        assertEquals(listOf("7.57", "1.52", "0.91"), lines.map { it.text("fixedDiscountAmount") })
        assertTrue(lines.none { "discountPercent" in it })
    }

    @Test
    fun paddedDecimalsAndWholeLbpAmountsAreShared() {
        val line = loaded[2].with("quantity" to "3.000000", "unitPrice" to "1000.0000")
        val shares = assertNotNull(discounted("100", currency = "LBP", lines = listOf(line, line, line)))
        assertEquals(listOf("33", "33", "34"), shares.map { it.text("fixedDiscountAmount") })
    }

    @Test
    fun aZeroInvoiceDiscountRemovesAllAndABadOneIsRefused() {
        for (isPercent in listOf(false, true)) {
            val lines = assertNotNull(discounted("0", isPercent))
            assertTrue(lines.none { "discountPercent" in it || "fixedDiscountAmount" in it })
        }
        assertNull(discounted("66.01"))
        assertNull(discounted("101", isPercent = true))
        assertNull(discounted("abc"))
    }

    @Test
    fun reasonPriceAndDueDateAreValidated() {
        fun error(lines: List<JsonObject> = loaded, due: String = "2026-12-30", reason: String = "typo") =
            revisionError(lines, "USD", "2026-12-01", due, "", reason)
        assertNull(error())
        assertNotNull(error(reason = " a "))
        assertNotNull(error(due = "2026-11-30"))
        assertNotNull(error(lines = listOf(loaded[0].with("unitPrice" to ""))))
    }
}
