package org.bayoumebytes.ledgerflow.features.reports.data.dto

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.bayoumebytes.ledgerflow.features.dashboard.presentation.DashboardPeriod
import kotlin.time.Instant

class DashboardReportsTest {
    @Test
    fun retainsSeparateCurrencyTotalsAndNullableInventoryCosts() {
        val report = Json.decodeFromString<ReportsDto>("""
{
  "period": {
    "from": "2026-01-01",
    "to": "2026-11-26",
    "timeZone": "UTC"
  },
  "generatedAt": "2026-11-26T14:51:32.241Z",
  "sales": {
    "invoicedSales": {
      "USD": "111.00",
      "LBP": "9945600.00"
    },
    "netSales": {
      "USD": "100.00",
      "LBP": "8960000.00"
    },
    "taxAmount": {
      "USD": "11.00",
      "LBP": "985600.00"
    },
    "postedInvoiceCount": 1
  },
  "collections": {
    "methods": [
      {
        "method": "cash",
        "paymentsReceived": {
          "USD": "50.00",
          "LBP": "4480000.00"
        },
        "paymentCount": 1
      }
    ],
    "totalReceived": {
      "USD": "50.00",
      "LBP": "4480000.00"
    },
    "paymentCount": 1
  },
  "expenses": {
    "categories": [],
    "totalExpenses": {
      "USD": "0.00",
      "LBP": "0.00"
    },
    "expenseCount": 0
  },
  "inventory": {
    "asOf": "2026-11-26T14:51:32.241Z",
    "usdToLbpRate": "89600.000000",
    "currentStockAtCost": null,
    "knownStockAtCost": {
      "USD": "0.00",
      "LBP": "0.00"
    },
    "currentStockAtSellingPrice": {
      "USD": "0.00",
      "LBP": "0.00"
    },
    "catalogueCost": null,
    "knownCatalogueCost": {
      "USD": "30.00",
      "LBP": "2688000.00"
    },
    "stockedProductCount": 0,
    "catalogueProductCount": 1,
    "missingStockCostCount": 0,
    "missingCatalogueCostCount": 0
  }
}
        """.trimIndent())
        assertEquals("111.00", report.sales.invoicedSales["USD"])
        assertEquals("9945600.00", report.sales.invoicedSales["LBP"])
        assertEquals("50.00", report.collections.totalReceived["USD"])
        assertEquals("0.00", report.expenses.totalExpenses["USD"])
        assertEquals("89600.000000", report.inventory.usdToLbpRate)
        assertNull(report.inventory.currentStockAtCost)
        assertNull(report.inventory.catalogueCost)
    }

    @Test
    fun yearToDateUsesActualUtcDate() {
        val now = Instant.parse("2026-11-26T23:59:59Z")
        assertEquals("2026-01-01" to "2026-11-26", DashboardPeriod.ThisYear.range(now))
        assertEquals("2026-11-01" to "2026-11-26", DashboardPeriod.ThisMonth.range(now))
    }

    @Test
    fun lastSevenDaysIncludesTodayAndCrossesYearBoundary() {
        val now = Instant.parse("2027-01-03T00:00:00Z")
        assertEquals("2026-12-28" to "2027-01-03", DashboardPeriod.LastSevenDays.range(now))
    }
}
