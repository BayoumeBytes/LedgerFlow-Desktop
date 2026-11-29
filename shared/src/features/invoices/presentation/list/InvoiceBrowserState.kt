package org.bayoumebytes.ledgerflow.features.invoices.presentation.list

import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceListQuery

/** Independent from the dashboard's five recent invoices. */
data class InvoiceBrowserState(
    val query: InvoiceListQuery = InvoiceListQuery(),
    val requestedPage: Int = 1,
    val result: InvoiceListState = InvoiceListState(loading = true),
)

