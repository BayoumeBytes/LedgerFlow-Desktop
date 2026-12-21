package org.bayoumebytes.ledgerflow.features.customers.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.ApiProblemDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPickerState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CustomerArchiveTest {
    private fun conflict(problem: ApiProblemDto?, status: Int = 409) = ApiHttpException(status, "x", problem)

    @Test
    fun customerReadsArchivedAt() {
        val json = Json { ignoreUnknownKeys = true }
        val archived = json.decodeFromString<CustomerDto>("""{"id":"1","archivedAt":"2026-12-01T10:00:00.000Z"}""")
        val active = json.decodeFromString<CustomerDto>("""{"id":"2","archivedAt":null}""")
        val legacy = json.decodeFromString<CustomerDto>("""{"id":"3"}""")
        assertTrue(archived.isArchived)
        assertFalse(active.isArchived)
        assertNull(legacy.archivedAt)
        assertFalse(legacy.isArchived)
    }

    @Test
    fun archivedConflictMatchesOnMessageOrCode() {
        val byMessage = ApiProblemDto(status = 409, detail = "Customer is archived; restore it first")
        val byNestMessage = ApiProblemDto(status = 409, message = JsonPrimitive("Customer is archived; restore it first"))
        val byCode = ApiProblemDto(status = 409, code = "CUSTOMER_ARCHIVED")
        assertTrue(conflict(byMessage).isCustomerArchivedConflict())
        assertTrue(conflict(byNestMessage).isCustomerArchivedConflict())
        assertTrue(conflict(byCode).isCustomerArchivedConflict())
    }

    @Test
    fun otherConflictsAreNotArchivedConflicts() {
        val version = ApiProblemDto(status = 409, detail = "Invoice was changed by someone else; reload and retry.")
        val funds = ApiProblemDto(status = 409, detail = "The amount exceeds the available payment funds.")
        val product = ApiProblemDto(status = 409, detail = "Product is archived")
        assertFalse(conflict(version).isCustomerArchivedConflict())
        assertFalse(conflict(funds).isCustomerArchivedConflict())
        assertFalse(conflict(product).isCustomerArchivedConflict())
        assertFalse(conflict(null).isCustomerArchivedConflict())
        // The status alone is never enough, and the archived text on another status is not a conflict.
        assertFalse(conflict(ApiProblemDto(status = 400, detail = "Customer is archived"), status = 400).isCustomerArchivedConflict())
        assertFalse(IllegalStateException("Customer is archived").isCustomerArchivedConflict())
    }

    @Test
    fun pickerBlocksArchivedSelectionAndClearsOnReselect() {
        val active = CustomerDto("1", name = "A")
        val archived = CustomerDto("2", name = "B", archivedAt = "2026-12-01T10:00:00.000Z")
        assertFalse(CustomerPickerState(selected = active).selectedArchived)
        assertTrue(CustomerPickerState(selected = archived).selectedArchived)
        assertTrue(CustomerPickerState(selected = active, archivedConflict = true).selectedArchived)
        assertFalse(CustomerPickerState(archivedConflict = true).selectedArchived)
        assertEquals("This customer is archived. Restore it to continue.", CUSTOMER_ARCHIVED_MESSAGE)
    }
}
