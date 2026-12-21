package org.bayoumebytes.ledgerflow.features.invoices.data.dto

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.*

class CreateInvoiceRequestTest {
    @Test
    fun sendsUuidReferencesAndPerItemDecimalStrings() {
        val request = CreateInvoiceRequest(
            customerId = "01a21509-474a-745e-8869-37109fe2973e",
            currency = "USD", issueDate = "2026-11-26", dueDate = "2026-12-26",
            notes = "Please include the invoice number with your payment.",
            items = listOf(CreateInvoiceItem("01a21509-692b-7f0f-a3a4-dc48c7a7a4b4", "2", "10", "10")),
        )
        val json = Json.parseToJsonElement(Json.encodeToString(request)).jsonObject
        assertEquals(setOf("customerId", "currency", "issueDate", "dueDate", "notes", "items"), json.keys)
        val item = json.getValue("items").jsonArray.single().jsonObject
        assertEquals(setOf("productId", "quantity", "discountPercent", "taxPercent"), item.keys)
        assertTrue(item.getValue("quantity").jsonPrimitive.isString)
        assertEquals("10", item.getValue("discountPercent").jsonPrimitive.content)
        assertEquals("10", item.getValue("taxPercent").jsonPrimitive.content)
    }

    @Test
    fun validatesDecimalTextWithoutFloatingPointRounding() {
        assertTrue(validInvoiceQuantity("0.000001"))
        assertFalse(validInvoiceQuantity("0.000000"))
        assertFalse(validInvoiceQuantity("-1"))
        assertTrue(validInvoicePercent("100.00"))
        assertTrue(validInvoicePercent("10.50"))
        assertFalse(validInvoicePercent("100.01"))
        assertFalse(validInvoicePercent("1e2"))
    }

    @Test
    fun rejectsMissingSelectionAndMixedCurrencies() {
        val line = ServerInvoiceLine("product-1", "Keyboard", "50.00", "USD")
        val state = CreateInvoiceState(issueDate = "2026-11-26", dueDate = "2026-12-26", lines = listOf(line))
        assertEquals("Select a customer.", state.validationError(false))
        assertNull(state.validationError(true))
        assertEquals("Products must use the invoice currency.", state.copy(currency = "LBP").validationError(true))
        assertEquals("Enter a valid date range.", state.copy(dueDate = "2026-11-01").validationError(true))
    }

    @Test
    fun decodesDraftCreationReceiptWithoutRequiringFullInvoiceDetails() {
        val receipt = Json.decodeFromString<InvoiceMutationReceipt>("""
            {"id":"invoice-1","version":1,"status":"DRAFT","invoiceNumber":null}
        """.trimIndent())
        assertEquals("invoice-1", receipt.id)
        assertEquals(1, receipt.version)
        assertNull(receipt.invoiceNumber)
    }

    private fun newItem() = ServerInvoiceLine(
        "new#1", " USB-C cable 2m ", "", "USD", quantity = "10", customPrice = "4.50", newItem = true, key = "new#1", unit = "piece",
    )

    @Test
    fun newItemLineIsAManualLineWithCreateProduct() {
        val item = Json.parseToJsonElement(Json.encodeToString(newItem().toRequest())).jsonObject
        assertEquals(setOf("description", "unit", "unitPrice", "quantity", "createProduct"), item.keys)
        assertEquals("USB-C cable 2m", item.getValue("description").jsonPrimitive.content)
        assertFalse(item.getValue("createProduct").jsonPrimitive.isString)
        assertEquals(true, item.getValue("createProduct").jsonPrimitive.boolean)
    }

    @Test
    fun createProductNeverCombinesWithProductOrColor() {
        assertFailsWith<IllegalArgumentException> { CreateInvoiceItem(productId = "p", quantity = "1", createProduct = true) }
        assertFailsWith<IllegalArgumentException> { CreateInvoiceItem(quantity = "1", colorCode = "W1", createProduct = true) }
    }

    @Test
    fun newItemPriceFollowsTheCatalogRule() {
        val state = CreateInvoiceState(issueDate = "2026-11-26", dueDate = "2026-12-26", lines = listOf(newItem()))
        assertNull(state.validationError(true))
        assertNotNull(state.copy(lines = listOf(newItem().copy(customPrice = "4.505"))).validationError(true))
        assertNotNull(state.copy(lines = listOf(newItem().copy(customPrice = ""))).validationError(true))
        assertNotNull(state.copy(lines = listOf(newItem().copy(name = "   "))).validationError(true))
        assertNotNull(state.copy(lines = listOf(newItem().copy(unit = " "))).validationError(true))
        val lbp = state.copy(currency = "LBP")
        assertNotNull(lbp.validationError(true))
        assertNull(lbp.copy(lines = listOf(newItem().copy(customPrice = "450000"))).validationError(true))
    }

    @Test
    fun loadedManualDraftLineIsSentAsANewItem() {
        val loaded = JsonObject(mapOf(
            "description" to JsonPrimitive(" Cable "), "unit" to JsonPrimitive(" "), "quantity" to JsonPrimitive("2"),
            "unitPrice" to JsonPrimitive("4.50"), "colorCode" to JsonPrimitive(""), "hex" to JsonPrimitive(" "),
        ))
        val item = draftRequestItem(loaded, loaded)
        assertEquals(setOf("description", "unit", "unitPrice", "quantity", "createProduct"), item.keys)
        assertEquals("piece", item.text("unit"))
        assertEquals("Cable", item.text("description"))
        assertEquals(true, item.getValue("createProduct").jsonPrimitive.boolean)
    }
}
