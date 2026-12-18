package org.bayoumebytes.ledgerflow.features.inventory.presentation

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber

/** Badge text shared by the inventory list, product detail and dashboard. */
fun stockStatus(isActive: Boolean, tracksStock: Boolean, quantity: DecimalNumber, isLowStock: Boolean): String = when {
    !isActive -> "Archived"
    !tracksStock -> "Stock not tracked"
    quantity.isNegative -> "Negative stock"
    isLowStock -> "Low stock"
    else -> "In stock"
}
