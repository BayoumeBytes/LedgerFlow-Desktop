package org.bayoumebytes.ledgerflow.features.customers.presentation.edit

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

class EditCustomerRequestTest {
    @Test
    fun initializesEditFieldsFromTheLoadedProfile() {
        val customer = CustomerDto(
            id = "customer-1", name = "Ahmad", email = "ahmad@example.com",
            phone = "+96181000000", addressLine = "Hamra", city = "Beirut",
        )
        val form = customer.toEditState()
        assertEquals("Ahmad", form.name)
        assertEquals("ahmad@example.com", form.email)
        assertEquals("+96181000000", form.phone)
        assertEquals("Hamra", form.addressLine)
        assertEquals("Beirut", form.city)
        assertFalse(form.includeOpeningBalance)
        assertNull(form.validationError())
        assertEquals("Ahmad", customer.name)
    }

    @Test
    fun patchClearsOptionalFieldsAndCannotSendOpeningBalance() {
        val form = CustomerDto("customer-1", name = "Ahmad", phone = "03639678").toEditState()
            .copy(name = " Ahmad updated ", email = " ", addressLine = "", city = " ", includeOpeningBalance = true)
        val request = form.toUpdateRequest()
        val json = Json.parseToJsonElement(Json.encodeToString(request)).jsonObject
        assertEquals(setOf("name", "email", "phone", "addressLine", "city"), json.keys)
        assertEquals("Ahmad updated", request.name)
        assertEquals(JsonNull, json["email"])
        assertEquals(JsonNull, json["addressLine"])
        assertEquals(JsonNull, json["city"])
        assertFalse("openingBalance" in json)
        assertFalse("id" in json)
    }
}
