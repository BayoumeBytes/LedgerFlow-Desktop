package org.bayoumebytes.ledgerflow.features.customers.data.dto

import kotlinx.serialization.json.Json
import kotlin.test.*
import org.bayoumebytes.ledgerflow.core.ui.MissingFieldValue
import org.bayoumebytes.ledgerflow.core.ui.moneyOrMissing
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayUnpaidBalance
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentPageDto
import org.bayoumebytes.ledgerflow.features.statements.data.dto.CustomerStatementDto
import org.bayoumebytes.ledgerflow.core.model.validDateRange

class CustomerFinancialReadsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun balanceUsesImportedOpeningAndNetAmountsInAccountingCurrency() {
        val balance = json.decodeFromString<CustomerBalanceDto>("""
            {
              "customerId":"customer-1","accountingCurrency":"USD","asOf":"2026-11-27T11:46:21.341Z",
              "summary":{"outstandingReceivables":"0.00","unallocatedCredits":"0.00",
                "importedOpeningNet":"200.00","netBalance":"338.50"},
              "receivablesByCurrency":[],"creditPosition":"DEBTOR","ledgerStatus":"RECONCILED"
            }
        """.trimIndent())
        assertEquals("$200.00", moneyOrMissing(balance.summary?.importedOpeningNet, balance.accountingCurrency))
        assertEquals("$338.50", moneyOrMissing(balance.summary?.netBalance, balance.accountingCurrency))
        assertEquals("3,000,000LBP", moneyOrMissing("3000000.00", "LBP"))
        assertEquals(MissingFieldValue, moneyOrMissing(null, "USD"))
        assertEquals("0.00", moneyOrMissing("0.00", null))
    }

    @Test
    fun customerDetailCurrentBalanceShowsUnpaidReceivablesWithoutSubtractingCredits() {
        val balance = json.decodeFromString<CustomerBalanceDto>("""
            {
              "customerId":"customer-1","accountingCurrency":"USD",
              "summary":{"outstandingReceivables":"150.00","unallocatedCredits":"200.00","netBalance":"-50.00"}
            }
        """.trimIndent())

        assertEquals("$150.00", balance.displayUnpaidBalance())
    }

    @Test
    fun paymentRowsKeepNullableReferenceAndExactAmount() {
        val page = json.decodeFromString<PaymentPageDto>("""
            {"data":[{"id":"payment-1","reference":null,"paidAt":"2026-11-27T10:00:00Z","amount":"50.00","currency":"USD"}],
             "pagination":{"page":1,"pageSize":5,"total":1,"totalPages":1,"hasNextPage":false}}
        """.trimIndent())
        assertNull(page.data.single().reference)
        assertEquals("payment-1", page.data.single().id)
        assertEquals("50.00", page.data.single().amount)
        assertEquals(5, page.pagination.pageSize)
    }

    @Test
    fun statementKeepsServerRunningBalancesAndSnapshotCutoff() {
        val report = json.decodeFromString<CustomerStatementDto>("""
            {"customer":{"id":"customer-1","name":"bayoumi"},"accountingCurrency":"USD",
             "period":{"from":"2026-11-01","to":"2026-11-27","timezone":"UTC"},"cutoff":"4",
             "summary":{"openingBalance":"200.00","totalDebits":"100.00","totalCredits":"50.00","closingBalance":"250.00"},
             "entries":[
               {"id":"entry-1","date":"2026-11-25","type":"INVOICE","reference":"INV-1","debit":"100.00","credit":"0.00","balance":"300.00"},
               {"id":"entry-2","date":"2026-11-26","type":"PAYMENT","reference":"PAY-1","debit":"0.00","credit":"50.00","balance":"250.00"}],
             "pagination":{"page":1,"pageSize":25,"total":2,"totalPages":1,"hasNextPage":false}}
        """.trimIndent())
        assertEquals("4", report.cutoff)
        assertEquals("250.00", report.entries.last().balance)
        assertEquals("250.00", report.summary?.closingBalance)
        assertEquals("UTC", report.period?.timezone)
        assertTrue(validDateRange("2026-11-01", "2026-11-27"))
        assertFalse(validDateRange("", "2026-11-27"))
        assertFalse(validDateRange("2026-11-28", "2026-11-27"))
        assertFalse(validDateRange("2026-02-30", "2026-11-27"))
    }

    @Test
    fun emptyStatementRemainsValidWithoutInventingEntries() {
        val report = json.decodeFromString<CustomerStatementDto>("""
            {"customer":{"id":"customer-1","name":"bayoumi"},"accountingCurrency":"USD",
             "period":{"from":"2026-01-01","to":"2026-11-30","timezone":"UTC"},"cutoff":"4",
             "summary":{"openingBalance":"0.00","totalDebits":"0.00","totalCredits":"0.00","closingBalance":"0.00"},
             "entries":[],"pagination":{"page":1,"pageSize":25,"total":0,"totalPages":0,"hasNextPage":false}}
        """.trimIndent())
        assertTrue(report.entries.isEmpty())
        assertEquals("$0.00", moneyOrMissing(report.summary?.closingBalance, report.accountingCurrency))
    }
}
