package org.bayoumebytes.ledgerflow.features.statements.data.dto

import kotlinx.serialization.json.Json
import kotlin.test.*
import org.bayoumebytes.ledgerflow.core.ui.detailValue
import org.bayoumebytes.ledgerflow.core.ui.moneyOrMissing
import org.bayoumebytes.ledgerflow.features.statements.presentation.remote.statementEntryTypeLabel

class StatementResponseTest {
    @Test
    fun decodesCompleteStatementEntryAndPreservesServerBalances() {
        val report = Json.decodeFromString<CustomerStatementDto>("""
            {
              "customer":{"id":"customer-1","name":"bayoumi"},
              "accountingCurrency":"USD",
              "period":{"from":"2026-01-01","to":"2026-11-30","timezone":"UTC"},
              "cutoff":"5",
              "summary":{"openingBalance":"0.00","totalDebits":"55.50","totalCredits":"0.00","closingBalance":"55.50"},
              "entries":[{
                "id":"entry-1","date":"2026-11-27","effectiveAt":"2026-11-27T11:50:21.281Z",
                "postedAt":"2026-11-27T11:50:21.351Z","type":"INVOICE","sourceType":"INVOICE",
                "sourceId":"invoice-1","reference":"INV-20261127-0002","description":"Invoice issued",
                "debit":"55.50","credit":"0.00","transaction":{"currency":"USD","amount":"55.50"},
                "exchangeRate":null,"provenance":"NATIVE","balance":"55.50"
              }],
              "pagination":{"page":1,"pageSize":25,"total":1,"totalPages":1,"hasNextPage":false}
            }
        """.trimIndent())
        val entry = report.entries.single()
        assertEquals("5", report.cutoff)
        assertEquals("bayoumi", report.customer?.name)
        assertEquals("Invoice issued", entry.description)
        assertEquals("NATIVE", entry.provenance)
        assertEquals("invoice-1", entry.sourceId)
        assertEquals("55.50", entry.transaction?.amount)
        assertEquals("$55.50", moneyOrMissing(entry.debit, report.accountingCurrency))
        assertEquals("55.50", entry.balance)
        assertEquals("55.50", report.summary?.closingBalance)
        assertEquals(25, report.pagination?.pageSize)
    }

    @Test
    fun absentOptionalEntryFieldsUseDashesWithoutInventingReferences() {
        val report = Json.decodeFromString<CustomerStatementDto>("""
            {"accountingCurrency":"LBP","entries":[{"debit":"3000000.00"}]}
        """.trimIndent())
        val entry = report.entries.single()
        assertEquals("—", entry.reference.detailValue())
        assertEquals("—", entry.date.detailValue())
        assertEquals("3,000,000LBP", moneyOrMissing(entry.debit, report.accountingCurrency))
        assertNull(report.summary)
    }

    @Test
    fun advanceReceiptsAreIdentifiedAsAdvancePayments() {
        assertEquals("Advance payment", statementEntryTypeLabel("PAYMENT", "Advance payment"))
        assertEquals("Payment", statementEntryTypeLabel("PAYMENT", "Invoice payment"))
    }
}
