package org.bayoumebytes.ledgerflow.features.invoices.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class VoidInvoiceRequest(val version: Int, val reason: String)

@Serializable
data class VoidInvoiceReceipt(
    val id: String,
    val status: String,
    val version: Int,
    val invoiceNumber: String? = null,
    val correctionId: String? = null,
)
