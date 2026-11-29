package org.bayoumebytes.ledgerflow.features.customers.data.dto

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.bayoumebytes.ledgerflow.features.customers.presentation.customerValue
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayAddress
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayCurrentBalance
import org.bayoumebytes.ledgerflow.features.customers.presentation.list.CustomerListState

class CustomerPageDtoTest {
    private val response = """
        {
          "data": [{
            "id": "01a21509-474a-745e-8869-37109fe2973e",
            "name": "abdallah alaaeddine",
            "email": "test@gmail.com",
            "phone": "961814491168",
            "addressLine": null,
            "city": null,
            "taxId": null,
            "notes": null,
            "createdAt": "2026-11-25T23:27:39.338Z",
            "updatedAt": "2026-11-25T23:27:39.338Z"
          }],
          "pagination": {
            "page": 1, "pageSize": 20, "total": 1,
            "totalPages": 1, "hasNextPage": false
          }
        }
    """.trimIndent()

    @Test
    fun decodesCustomerProfileAndTwentyRowPagination() {
        val page = Json.decodeFromString<CustomerPageDto>(response)
        val customer = page.data.single()
        assertEquals("abdallah alaaeddine", customer.name)
        assertEquals("961814491168", customer.phone)
        assertNull(customer.addressLine)
        assertNull(customer.city)
        assertEquals(20, page.pagination.pageSize)
        assertEquals(1L, page.pagination.total)
        assertEquals("—", customer.displayAddress())
    }

    @Test
    fun missingAndBlankFieldsRenderAsDashesWithoutDemoValues() {
        val customer = Json.decodeFromString<CustomerDto>("""{"id":"customer-2"}""")
        assertEquals("—", customer.name.customerValue())
        assertEquals("—", customer.email.customerValue())
        assertEquals("—", "  ".customerValue())
        assertEquals("Beirut", customer.copy(city = "Beirut").displayAddress())
        assertEquals("Hamra, Beirut", customer.copy(addressLine = "Hamra", city = "Beirut").displayAddress())
    }

    @Test
    fun searchMatchesLoadedPageWithoutMutatingRecordsOrPagination() {
        val page = Json.decodeFromString<CustomerPageDto>(response)
        val state = CustomerListState(loading = false, customers = page.data, pagination = page.pagination)
        assertEquals(page.data, state.copy(search = " ABDALLAH ").visibleCustomers)
        assertEquals(page.data, state.copy(search = "TEST@GMAIL").visibleCustomers)
        assertEquals(page.data, state.copy(search = "4491168").visibleCustomers)
        assertTrue(state.copy(search = "no match").visibleCustomers.isEmpty())
        assertEquals(1L, state.pagination?.total)
        assertEquals(page.data, state.customers)
    }

    @Test
    fun acceptsEmptyPagesAndRetainsUnsearchableProfilesWhenSearchIsEmpty() {
        val page = Json.decodeFromString<CustomerPageDto>("""
            {"data":[],"pagination":{
              "page":1,"pageSize":20,"total":0,"totalPages":0,"hasNextPage":false
            }}
        """.trimIndent())
        assertTrue(page.data.isEmpty())
        val unknown = CustomerDto("customer-3")
        assertEquals(listOf(unknown), CustomerListState(customers = listOf(unknown)).visibleCustomers)
    }

    @Test
    fun listAndDetailEndpointsReuseTheSameProfileContract() {
        val page = Json.decodeFromString<CustomerPageDto>(response)
        val detailBody = Json.parseToJsonElement(response).jsonObject.getValue("data").jsonArray.single()
        val detail = Json.decodeFromString<CustomerDto>(detailBody.toString())
        assertEquals(page.data.single(), detail)
        assertEquals("abdallah alaaeddine", detail.name)
        assertEquals("test@gmail.com", detail.email)
        assertNull(detail.addressLine)
        assertNull(detail.notes)
    }

    @Test
    fun readsCurrentBalanceDirectlyFromCustomerList() {
        val page = Json.decodeFromString<CustomerPageDto>("""
            {"data":[
              {"id":"customer-1","name":"bayoumi","currentBalance":{"amount":"55.50","currency":"USD"}},
              {"id":"customer-2","name":"abdallah alaaeddine","currentBalance":{"amount":"505.00","currency":"USD"}}
            ],"pagination":{"page":1,"pageSize":20,"total":2,"totalPages":1,"hasNextPage":false}}
        """.trimIndent())
        assertEquals("$55.50", page.data[0].displayCurrentBalance())
        assertEquals("$505.00", page.data[1].displayCurrentBalance())
        assertEquals("55.50", page.data[0].currentBalance?.amount)
    }

    @Test
    fun missingOrZeroBalancesDisplayZeroAndOtherValuesKeepCurrency() {
        val customer = CustomerDto("customer-1")
        assertEquals("0", customer.displayCurrentBalance())
        assertEquals("0", customer.copy(currentBalance = CustomerMoneyDto(null, "USD")).displayCurrentBalance())
        for (amount in listOf("0", "0.00", "-0.000", "+0.00")) {
            assertEquals("0", customer.copy(currentBalance = CustomerMoneyDto(amount, "USD")).displayCurrentBalance())
        }
        assertEquals("3,000,000LBP", customer.copy(currentBalance = CustomerMoneyDto("3000000.00", "LBP")).displayCurrentBalance())
    }
}
