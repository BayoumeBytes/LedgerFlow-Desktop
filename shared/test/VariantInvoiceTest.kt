package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.*
import kotlin.test.*

class VariantInvoiceTest {
    private val colorLine = ServerInvoiceLine("p1", "Wood", "10.00", "USD", hasVariants = true)
    private fun state(vararg lines: ServerInvoiceLine) =
        CreateInvoiceState(issueDate = "2026-12-01", dueDate = "2026-12-31", lines = lines.toList())
    private fun keys(item: CreateInvoiceItem) = Json.parseToJsonElement(Json.encodeToString(item)).jsonObject.keys

    @Test
    fun colorIsOptionalAndTypedSwatchesAreValidated() {
        assertNull(state(colorLine).validationError(true))
        assertNull(state(colorLine.copy(colorCode = "LM 204")).validationError(true))
        assertEquals("Enter the swatch as #RRGGBB.", state(colorLine.copy(colorCode = "LM", hex = "red")).validationError(true))
        assertEquals(setOf("productId", "quantity"), keys(state(colorLine).requestItems().single()))
    }

    @Test
    fun savedColorSendsOnlyItsCodeOnAnyProduct() {
        val line = ServerInvoiceLine("p2", "Keyboard", "50.00", "USD", colorCode = "LM-204", colorName = "Walnut", savedColor = true)
        assertEquals(setOf("productId", "quantity", "colorCode"), keys(state(line).requestItems().single()))
    }

    @Test
    fun colorLineSendsOneIdentifierWithoutPriceOrZeroPercents() {
        val typed = state(colorLine.copy(colorCode = " lm 204 ", colorName = " ", hex = "#AABBCC")).requestItems().single()
        assertEquals(setOf("productId", "quantity", "colorCode", "hex"), keys(typed))
        assertEquals("lm 204", typed.colorCode)
        val preserved = state(colorLine.copy(variantId = "v1", colorCode = "LM", colorName = "Walnut")).requestItems().single()
        assertEquals(setOf("productId", "quantity", "variantId"), keys(preserved))
        val discounted = state(colorLine.copy(colorCode = "LM")).copy(discount = "5", discountIsPercent = true).requestItems().single()
        assertEquals("5", discounted.discountPercent)
        assertNull(discounted.taxPercent)
    }

    @Test
    fun plainInvoiceOmitsZeroPercentsAndKeepsChangedOnes() {
        val plain = state(ServerInvoiceLine("p2", "Keyboard", "50.00", "USD")).requestItems().single()
        assertEquals(setOf("productId", "quantity"), keys(plain))
        val taxed = state(ServerInvoiceLine("p2", "Keyboard", "50.00", "USD")).copy(taxPercent = "11").requestItems().single()
        assertEquals(setOf("productId", "quantity", "taxPercent"), keys(taxed))
    }

    private fun json(vararg pairs: Pair<String, String>) = JsonObject(pairs.associate { it.first to JsonPrimitive(it.second) })

    @Test
    fun loadedDraftLineKeepsItsVariantUntilTheCodeChanges() {
        val original = json("productId" to "p1", "variantId" to "v1", "colorCode" to "LM-204", "colorName" to "Walnut", "unitPrice" to "12", "quantity" to "1", "taxPercent" to "0.00")
        val untouched = draftRequestItem(original, original)
        assertEquals(setOf("productId", "variantId", "quantity"), untouched.keys)
        val recolored = draftRequestItem(JsonObject(original - "colorName" + ("colorCode" to JsonPrimitive("W1"))), original)
        assertEquals(setOf("productId", "colorCode", "quantity"), recolored.keys)
        assertEquals("W1", recolored.text("colorCode"))
        val manual = json("description" to "Fee", "unit" to "piece", "quantity" to "1", "unitPrice" to "3")
        // A line without a product is a new item: sent as a manual line with createProduct = true.
        assertEquals(JsonObject(manual + ("createProduct" to JsonPrimitive(true))), draftRequestItem(manual, manual))
    }

    @Test
    fun draftLineCanGainOrDropAColor() {
        val plain = json("productId" to "p1", "quantity" to "1", "unitPrice" to "12")
        val colored = draftRequestItem(JsonObject(plain + ("colorCode" to JsonPrimitive("W1"))), plain)
        assertEquals(setOf("productId", "colorCode", "quantity"), colored.keys)
        val original = json("productId" to "p1", "variantId" to "v1", "colorCode" to "LM-204", "quantity" to "1")
        val cleared = draftRequestItem(JsonObject(original + ("colorCode" to JsonPrimitive(""))), original)
        assertEquals(setOf("productId", "quantity"), cleared.keys)
    }

    @Test
    fun descriptionCarriesTheColorSnapshot() {
        val line = InvoiceDetailLineDto(description = "Wood", colorCode = "LM-204", colorName = "Walnut")
        assertEquals("Wood · LM-204 Walnut", line.descriptionWithColor())
        assertEquals("Wood · LM-204", line.copy(colorName = "LM-204").descriptionWithColor())
        assertEquals("Wood", line.copy(colorCode = null, colorName = null).descriptionWithColor())
    }
}
