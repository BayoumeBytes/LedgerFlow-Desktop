package org.bayoumebytes.ledgerflow.features.inventory.presentation

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.InventoryBalanceDto

/** Badge text shared by the inventory list, product detail and dashboard. */
fun stockStatus(isActive: Boolean, tracksStock: Boolean, quantity: DecimalNumber, isLowStock: Boolean): String = when {
    !isActive -> "Archived"
    !tracksStock -> "Stock not tracked"
    quantity.isNegative -> "Negative stock"
    isLowStock -> "Low stock"
    else -> "In stock"
}

/** Variant rows worth listing: archived colors stay visible only while they still hold stock. */
fun List<InventoryBalanceDto>.listedVariants(): List<InventoryBalanceDto> =
    filter { it.variant != null && (it.variant.isActive || !it.quantity.isZero) }

fun InventoryBalanceDto.colorLabel(): String = variant?.let { "${it.color.code} – ${it.color.name}" }.orEmpty()
