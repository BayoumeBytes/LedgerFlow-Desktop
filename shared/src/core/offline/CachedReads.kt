package org.bayoumebytes.ledgerflow.core.offline

import io.ktor.http.Url
import kotlinx.serialization.json.*

/** Read models for existing screens. Amounts are copied from server snapshots, never recalculated. */
internal fun CachePartition.cachedRead(url: Url, apiPath: String): String? {
    val parts = url.encodedPath.removePrefix(apiPath.trimEnd('/')).trim('/').split('/')
    if (parts.size == 2 && records[parts[0]]?.get(parts[1])?.tombstone == true) return null
    val queryKey = url.encodedPath + url.encodedQuery.takeIf { it.isNotEmpty() }?.let { "?$it" }.orEmpty()
    responses[queryKey]?.let { return it }
    if (parts.size == 2) records[parts[0]]?.get(parts[1])?.let { if (!it.tombstone) return it.body?.toString() }
    val resource = when {
        parts.size == 1 -> parts[0]
        parts.size == 3 && parts[0] == "customers" && parts[2] in setOf("invoices", "payments") -> parts[2]
        parts.size == 3 && parts[0] == "invoices" && parts[2] == "credit-notes" -> "credit-notes"
        else -> return null
    }
    if (resource !in setOf("customers", "products", "invoices", "payments", "credit-notes", "refunds", "expenses")) return null
    if (!bootstrapped && !records.containsKey(resource)) return null
    var rows = records[resource].orEmpty().values
        .filter { !it.tombstone && (!it.archived || url.parameters["includeArchived"] == "true") }
        .mapNotNull { it.body }
    if (parts.size == 3) rows = rows.filter { row ->
        if (parts[0] == "invoices") row.text("invoiceId") == parts[1]
        else (row.text("customerId") ?: (row["customer"] as? JsonObject)?.text("id")) == parts[1]
    }
    rows = rows.map { row ->
        if (resource == "customers") customerSummary(row, apiPath) else summary(resource, row)
    }
    val search = url.parameters["search"] ?: url.parameters["invoiceNumber"] ?: url.parameters["reference"]
    if (!search.isNullOrBlank()) rows = rows.filter { row ->
        listOf("name", "sku", "email", "phone", "invoiceNumber", "reference").any { row.text(it)?.contains(search, true) == true }
    }
    for (field in listOf("status", "paymentStatus", "currency", "customerId", "reasonCode")) {
        url.parameters[field]?.let { expected -> rows = rows.filter { it.text(field) == expected } }
    }
    url.parameters["paymentMethod"]?.let { expected -> rows = rows.filter { it.text("paymentMethod") == expected } }
    url.parameters["customerName"]?.let { value -> rows = rows.filter { it.text("customerName").orEmpty().contains(value, true) } }
    if (url.parameters["overdue"] == "true") rows = rows.filter { it["isOverdue"] == JsonPrimitive(true) }
    url.parameters["hasReturn"]?.let { value -> rows = rows.filter { it["hasReturn"] == JsonPrimitive(value == "true") } }
    val dateKey = when (resource) { "invoices" -> "issueDate"; "payments" -> "paidAt"; "credit-notes", "refunds" -> "postedAt"; else -> "createdAt" }
    val from = url.parameters["issueFrom"] ?: url.parameters["from"]
    val to = url.parameters["issueTo"] ?: url.parameters["to"]
    if (from != null) rows = rows.filter { it.text(dateKey)?.substringBefore('T')?.let { day -> day >= from } == true }
    if (to != null) rows = rows.filter { it.text(dateKey)?.substringBefore('T')?.let { day -> day <= to } == true }
    rows = rows.sortedWith(compareBy<JsonObject> { it.text(dateKey).orEmpty() }.thenBy { it.text("id").orEmpty() })
    if (url.parameters["sort"]?.startsWith('-') != false) rows = rows.asReversed()
    val page = (url.parameters["page"]?.toIntOrNull() ?: 1).coerceIn(1, 100_000)
    val size = (url.parameters["pageSize"]?.toIntOrNull() ?: 25).coerceIn(1, 100)
    return buildJsonObject {
        put("data", JsonArray(rows.drop((page - 1) * size).take(size)))
        put("pagination", buildJsonObject {
            put("page", page); put("pageSize", size); put("total", rows.size)
            put("totalPages", (rows.size + size - 1) / size); put("hasNextPage", page.toLong() * size < rows.size)
        })
    }.toString()
}
private fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull
private fun CachePartition.customerSummary(row: JsonObject, apiPath: String): JsonObject {
    val id = row.text("id") ?: return row
    val balance = responses["${apiPath.trimEnd('/')}/customers/$id/balance"]?.let { Json.parseToJsonElement(it) as? JsonObject } ?: return row
    val amount = (balance["summary"] as? JsonObject)?.get("netBalance") ?: return row
    val currency = balance["accountingCurrency"] ?: return row
    return JsonObject(row + ("currentBalance" to buildJsonObject { put("amount", amount); put("currency", currency) }))
}
private fun summary(resource: String, row: JsonObject): JsonObject = when (resource) {
    "invoices" -> invoiceSummary(row)
    "credit-notes" -> buildJsonObject {
        row.forEach { (key, value) -> put(key, value) }
        put("amount", (row["totals"] as? JsonObject)?.get("total") ?: row["amount"] ?: JsonNull)
        put("hasReturn", row["restock"] == JsonPrimitive(true) && row.text("status") == "ISSUED")
        put("postedAt", row["issuedAt"]?.takeUnless { it == JsonNull } ?: row["createdAt"] ?: JsonNull)
    }
    else -> row
}
private fun invoiceSummary(row: JsonObject): JsonObject {
    val totals = row["totals"] as? JsonObject ?: return row
    val dates = row["dates"] as? JsonObject
    val customer = row["customer"] as? JsonObject
    val corrections = row["corrections"] as? JsonObject
    return buildJsonObject {
        listOf("id", "invoiceNumber", "currency", "status", "paymentStatus", "isOverdue").forEach { key -> row[key]?.let { put(key, it) } }
        listOf("total", "credited", "netTotal", "amountDue").forEach { key -> put(key, totals[key] ?: JsonNull) }
        put("customerId", customer?.get("id") ?: JsonNull)
        put("issueDate", dates?.get("issueDate") ?: JsonNull)
        put("dueDate", dates?.get("dueDate")?.takeUnless { it == JsonNull } ?: JsonPrimitive("—"))
        put("customerName", customer?.get("name")?.takeUnless { it == JsonNull } ?: JsonPrimitive("—"))
        put("hasReturns", corrections?.get("hasReturns") ?: JsonPrimitive(false))
        put("creditNoteCount", corrections?.get("creditNoteCount") ?: JsonPrimitive(0))
    }
}
