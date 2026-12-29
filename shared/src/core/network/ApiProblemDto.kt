package org.bayoumebytes.ledgerflow.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/** LedgerFlow v1 application/problem+json response. */
@Serializable
data class ApiProblemDto(
    val type: String = "about:blank",
    val title: String = "Request failed",
    val status: Int = 0,
    val detail: String = "",
    val code: String = "",
    val instance: String = "",
    val traceId: String = "",
    val action: String? = null,
    val maskedEmail: String? = null,
    val otherMemberCount: Int? = null,
    val errors: List<String>? = null,
    val message: JsonElement? = null,
    val error: String? = null,
)

fun ApiProblemDto.userMessage(): String? {
    val nestMessage = when (val value = message) {
        is JsonPrimitive -> value.content
        is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.content }.joinToString("; ")
        else -> null
    }?.takeIf(String::isNotBlank)
    return nestMessage ?: detail.takeIf(String::isNotBlank) ?: errors?.joinToString("; ")?.takeIf(String::isNotBlank)
}
