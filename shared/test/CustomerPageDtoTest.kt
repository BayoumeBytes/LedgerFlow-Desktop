package org.example.ktckmp.features.customers.data.dto

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.example.ktckmp.features.customers.presentation.customerValue
import org.example.ktckmp.features.customers.presentation.displayAddress
import org.example.ktckmp.features.customers.presentation.list.CustomerListState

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
}
