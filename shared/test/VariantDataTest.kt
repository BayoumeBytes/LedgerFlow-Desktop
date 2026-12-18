@file:OptIn(io.ktor.utils.io.InternalAPI::class)

package org.bayoumebytes.ledgerflow.features.colors.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.colors.data.dto.*
import org.bayoumebytes.ledgerflow.features.company.data.CompanyMembersRepository
import org.bayoumebytes.ledgerflow.features.company.data.dto.UpdatePermissionsRequest
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.*
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.*
import org.bayoumebytes.ledgerflow.features.products.data.ProductVariantRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.*
import kotlin.test.*

class VariantDataTest {
    private data class Captured(val method: HttpMethod, val path: String, val body: String?, val key: String?)
    private val json = Json { ignoreUnknownKeys = true }

    private fun client(status: HttpStatusCode = HttpStatusCode.OK, requests: MutableList<Captured>, body: String) =
        HttpClient(object : HttpClientEngineBase("variant-test") {
            override val config = HttpClientEngineConfig()
            override suspend fun execute(data: HttpRequestData): HttpResponseData {
                requests += Captured(data.method, data.url.encodedPath, (data.body as? TextContent)?.text, data.headers["Idempotency-Key"])
                return HttpResponseData(
                    status, GMTDate(), headersOf(HttpHeaders.ContentType, "application/json"),
                    HttpProtocolVersion.HTTP_1_1, ByteReadChannel(body.encodeToByteArray()), callContext(),
                )
            }
        }) { install(ContentNegotiation) { json(json) } }

    private val color = """{"id":"c1","code":"LM-204","codeKey":"LM204","name":"Walnut","hex":null,"isActive":true,"createdAt":"","updatedAt":""}"""

    @Test
    fun existingAndNewColorsAreDistinguished() = runBlocking {
        listOf(HttpStatusCode.OK to false, HttpStatusCode.Created to true).forEach { (status, created) ->
            val requests = mutableListOf<Captured>()
            val result = ColorRepository(client(status, requests, """{"created":$created,"color":$color}"""), "http://x/api/v1")
                .createColor(CreateColorRequest("lm 204", "Walnut"), "key-1")
            assertEquals(created, result.created)
            assertEquals("LM-204", result.color.code)
            assertEquals("key-1", requests.single().key)
            assertEquals(setOf("code", "name"), json.parseToJsonElement(requests.single().body!!).jsonObject.keys)
        }
    }

    @Test
    fun clearingASwatchSendsExplicitNullAndProblemsKeepServerDetail() = runBlocking {
        val body = json.parseToJsonElement(json.encodeToString(UpdateColorRequest("LM-204", "Walnut", null))).jsonObject
        assertEquals(JsonNull, body["hex"])
        val problem = """{"status":403,"detail":"Color LM 204 does not exist; ask an admin to add it","code":"FORBIDDEN"}"""
        val error = assertFailsWith<ApiHttpException> {
            ColorRepository(client(HttpStatusCode.Forbidden, mutableListOf(), problem), "http://x/api/v1").archiveColor("c1")
        }
        assertEquals("Color LM 204 does not exist; ask an admin to add it", error.problem?.detail)
    }

    @Test
    fun variantBulkPostsAnArrayWithRawQuantities() = runBlocking {
        val requests = mutableListOf<Captured>()
        val response = """{"created":0,"duplicates":[{"row":1,"colorId":"c1","code":"LM-204","variantId":"v1","isActive":false}],"duplicatesInRequest":[{"row":2,"colorId":"c1","code":"LM-204","mergedIntoRow":1}],"variants":[]}"""
        val result = ProductVariantRepository(client(requests = requests, body = response), "http://x/api/v1").createVariants(
            "p1", listOf(NewVariantRow(colorId = "c1", openingQuantity = DecimalNumber.of("0.000001")), NewVariantRow(colorCode = "LM 204")), "k",
        )
        assertEquals("/api/v1/products/p1/variants/bulk", requests.single().path)
        val rows = json.parseToJsonElement(requests.single().body!!).jsonArray
        assertEquals(setOf("colorId", "openingQuantity"), rows[0].jsonObject.keys)
        assertFalse(rows[0].jsonObject.getValue("openingQuantity").jsonPrimitive.isString)
        assertEquals("0.000001", rows[0].jsonObject.getValue("openingQuantity").jsonPrimitive.content)
        assertEquals(false, result.duplicates.single().isActive)
        assertEquals(1, result.duplicatesInRequest.single().mergedIntoRow)
        assertFailsWith<IllegalArgumentException> { NewVariantRow() }
        assertFailsWith<IllegalArgumentException> { NewVariantRow(colorId = "c1", colorCode = "x") }
        Unit
    }

    @Test
    fun revokingPermissionsSendsAnEmptyList() = runBlocking {
        val requests = mutableListOf<Captured>()
        val member = """{"userId":"u1","fullName":"A","username":"a","email":"a@x.test","phoneNumber":"","role":"MEMBER","permissions":[],"active":true}"""
        CompanyMembersRepository(client(requests = requests, body = member), "http://x/api/v1").updatePermissions("u1", UpdatePermissionsRequest(emptyList()))
        assertEquals(HttpMethod.Put, requests.single().method)
        assertEquals("/api/v1/company/members/u1/permissions", requests.single().path)
        assertEquals("""{"permissions":[]}""", requests.single().body)
    }

    @Test
    fun groupedInventoryBalanceDecodesVariantRows() {
        val balance = json.decodeFromString<InventoryBalanceDto>(
            """{"product":{"id":"p1","name":"Wood"},"companyId":"co","quantity":10.500001,"isLowStock":true,"variants":[
            {"product":{"id":"p1","name":"Wood"},"quantity":10.5,"isLowStock":false,"variant":{"id":"v1","color":{"id":"c1","code":"LM-204","name":"Walnut","hex":"#AA0000"},"lowStockThreshold":2,"isActive":true}},
            {"product":{"id":"p1","name":"Wood"},"quantity":0.000001,"isLowStock":true,"variant":{"id":"v2","color":{"id":"c2","code":"RAL9010","name":"White","hex":null},"isActive":false}}]}""",
        )
        assertEquals("10.500001", balance.quantity.toString())
        assertEquals(listOf("v1", "v2"), balance.variants?.map { it.variant?.id })
        assertEquals("0.000001", balance.variants?.last()?.quantity.toString())
        val movement = json.decodeFromString<InventoryMovementDto>(
            """{"id":"m","productId":"p1","variantId":"v1","quantityChange":-0.5,"quantityBefore":1,"quantityAfter":0.5,"reason":"SOLD"}""",
        )
        assertEquals("v1", movement.variantId)
    }

    @Test
    fun invoiceLinesDecodeColorSnapshotsAndRejectConflictingIdentifiers() {
        val line = json.decodeFromString<InvoiceDetailLineDto>("""{"variantId":"v1","colorCode":"LM-204","colorName":"Walnut","quantity":"2"}""")
        assertEquals("LM-204", line.colorCode)
        assertEquals("Walnut", line.colorName)
        assertFailsWith<IllegalArgumentException> { CreateInvoiceItem("p1", "1", variantId = "v1", colorCode = "LM") }
        assertFailsWith<IllegalArgumentException> { CreateInvoiceItem("p1", "1", variantId = "v1", colorName = "Walnut") }
        assertFailsWith<IllegalArgumentException> { CreateInvoiceItem("p1", "1", hex = "#000000") }
        val request = json.encodeToString(CreateInvoiceItem("p1", "1", colorCode = "LM 204"))
        assertEquals(setOf("productId", "quantity", "colorCode"), json.parseToJsonElement(request).jsonObject.keys)
    }
}
