package org.bayoumebytes.ledgerflow.features.customers.presentation.edit

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*

class CreateCustomerRequestTest {
    private val form = CreateCustomerState(name = " Ahmad ", email = " ahmad@example.com ", phone = " +96181000000 ")

    @Test
    fun sendsTrimmedProfileAndOmitsDisabledOpeningBalance() {
        val request = form.toRequest()
        val json = Json.parseToJsonElement(Json.encodeToString(request)).jsonObject
        assertEquals("Ahmad", request.name)
        assertEquals("ahmad@example.com", request.email)
        assertEquals("+96181000000", request.phone)
        assertFalse("openingBalance" in json)
        assertFalse("addressLine" in json)
        assertFalse("city" in json)
        assertNull(form.validationError())
    }

    @Test
    fun sendsOpeningAmountAsAnExactStringWithDirectionAndOptionalMetadata() {
        val state = form.copy(
            addressLine = " Hamra ", city = " Beirut ", includeOpeningBalance = true,
            openingAmount = "200.00", openingCurrency = "USD", openingDirection = "DEBIT",
            reference = " PRE-APP-1 ", openingNotes = " Existing debt ",
        )
        val json = Json.parseToJsonElement(Json.encodeToString(state.toRequest())).jsonObject
        val balance = json.getValue("openingBalance").jsonObject
        assertTrue(balance.getValue("amount").jsonPrimitive.isString)
        assertEquals("200.00", balance.getValue("amount").jsonPrimitive.content)
        assertEquals("DEBIT", balance.getValue("direction").jsonPrimitive.content)
        assertEquals("PRE-APP-1", balance.getValue("reference").jsonPrimitive.content)
        assertFalse("effectiveDate" in balance)
        assertEquals("CREDIT", state.copy(openingDirection = "CREDIT", openingCurrency = "LBP").toRequest().openingBalance?.direction)
        assertEquals("Hamra", state.toRequest().addressLine)
    }

    @Test
    fun validatesOpeningAmountAndDatesWithoutChangingUserInput() {
        val opening = form.copy(includeOpeningBalance = true, openingAmount = "200.00")
        assertNull(opening.copy(effectiveDate = "2028-02-29").validationError())
        assertNotNull(opening.copy(effectiveDate = "2027-02-29").validationError())
        assertNotNull(opening.copy(openingAmount = "-200.00").validationError())
        assertNotNull(opening.copy(openingAmount = "1.001").validationError())
        assertNull(opening.copy(openingAmount = "0.00").validationError())
        assertNotNull(opening.copy(name = "").validationError())
        assertEquals("200.00", opening.openingAmount)
    }

    @Test
    fun emailIsOptionalWhileNameAndPhoneRemainRequired() {
        val optional = form.copy(email = "  ")
        assertNull(optional.validationError())
        assertNull(optional.toRequest().email)
        val json = Json.parseToJsonElement(Json.encodeToString(optional.toRequest())).jsonObject
        assertFalse("email" in json)
        assertNotNull(form.copy(phone = " ").validationError())
        assertNotNull(form.copy(name = "").validationError())
        assertNotNull(form.copy(email = "invalid-email").validationError())
    }
}
