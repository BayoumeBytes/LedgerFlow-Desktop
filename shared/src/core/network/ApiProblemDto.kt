package org.bayoumebytes.ledgerflow.core.network

import kotlinx.serialization.Serializable

/** LedgerFlow v1 application/problem+json response. */
@Serializable
data class ApiProblemDto(
    val type: String = "about:blank",
    val title: String = "Request failed",
    val status: Int,
    val detail: String,
    val code: String,
    val instance: String,
    val traceId: String,
    val action: String? = null,
    val maskedEmail: String? = null,
    val errors: List<String>? = null,
)
