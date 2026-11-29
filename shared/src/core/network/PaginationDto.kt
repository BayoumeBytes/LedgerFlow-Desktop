package org.bayoumebytes.ledgerflow.core.network

import kotlinx.serialization.Serializable

/** Shared metadata for LedgerFlow's page/pageSize list responses. */
@Serializable
data class PaginationDto(
    val page: Int,
    val pageSize: Int,
    val total: Long,
    val totalPages: Int,
    val hasNextPage: Boolean,
)
