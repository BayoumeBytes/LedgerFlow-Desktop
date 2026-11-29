package org.bayoumebytes.ledgerflow.features.reports.data.dto

import kotlinx.serialization.Serializable

/** Monetary values are exact server-calculated decimal strings, kept separate by currency. */
@Serializable
data class ReportsDto(
    val period: ReportPeriodDto,
    val generatedAt: String,
    val sales: SalesReportDto,
    val collections: CollectionsReportDto,
    val expenses: ExpensesReportDto,
    val inventory: InventoryValuationDto,
)

@Serializable
data class ReportPeriodDto(val from: String, val to: String, val timeZone: String)

@Serializable
data class SalesReportDto(
    val invoicedSales: Map<String, String>,
    val netSales: Map<String, String>,
    val taxAmount: Map<String, String>,
    val postedInvoiceCount: Long,
)

@Serializable
data class CollectionsReportDto(
    val methods: List<CollectionMethodDto>,
    val totalReceived: Map<String, String>,
    val paymentCount: Long,
)

@Serializable
data class CollectionMethodDto(
    val method: String,
    val paymentsReceived: Map<String, String>,
    val paymentCount: Long,
)

@Serializable
data class ExpensesReportDto(
    val categories: List<ExpenseCategoryDto>,
    val totalExpenses: Map<String, String>,
    val expenseCount: Long,
)

@Serializable
data class ExpenseCategoryDto(val category: String, val amount: Map<String, String>, val expenseCount: Long)

@Serializable
data class InventoryValuationDto(
    val asOf: String,
    val usdToLbpRate: String,
    val currentStockAtCost: Map<String, String>?,
    val knownStockAtCost: Map<String, String>,
    val currentStockAtSellingPrice: Map<String, String>,
    val catalogueCost: Map<String, String>?,
    val knownCatalogueCost: Map<String, String>,
    val stockedProductCount: Long,
    val catalogueProductCount: Long,
    val missingStockCostCount: Long,
    val missingCatalogueCostCount: Long,
)
