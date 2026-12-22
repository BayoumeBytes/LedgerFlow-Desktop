package org.bayoumebytes.ledgerflow.features.invoices.data

/** Optional GET /invoices filters. Blank fields are omitted from the request. */
data class InvoiceListQuery(
    /** Free-text search box: invoice number or customer name. */
    val search: String = "",
    val invoiceNumber: String = "",
    val status: String = "",
    val paymentStatus: String = "",
    val customerName: String = "",
    val issueFrom: String = "",
    val issueTo: String = "",
    val overdue: Boolean = false,
    /** Also return archived invoices (sent as includeArchived=true). */
    val includeArchived: Boolean = false,
    /** Also return voided invoices (sent as includeVoided=true). */
    val includeVoided: Boolean = false,
)
