package org.bayoumebytes.ledgerflow.features.invoices.data

import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.userMessage

/**
 * The 409 `Cannot create a product for "<name>": its price does not fit a catalog price` an issue returns for a new-item line.
 * Other 409s (version conflict, archived customer) do not match and keep their own handling.
 */
fun Throwable.isCatalogPriceConflict(): Boolean {
    if (this !is ApiHttpException || statusCode != 409) return false
    val problem = problem ?: return false
    val text = listOfNotNull(problem.userMessage(), problem.detail, problem.title).joinToString(" ")
    return text.contains("Cannot create a product", ignoreCase = true) || text.contains("fit a catalog price", ignoreCase = true)
}

const val CATALOG_PRICE_HINT = "Edit the draft and correct the price of the new item, then issue it again."
