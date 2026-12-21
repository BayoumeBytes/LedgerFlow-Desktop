package org.bayoumebytes.ledgerflow.features.payments

import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.ApiProblemDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.overpaymentCredit
import org.bayoumebytes.ledgerflow.features.payments.presentation.openingAllocationError
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.customerPaymentError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CustomerPaymentTest {
    @Test
    fun partialPaymentLeavesNoCreditWarning() = assertNull(overpaymentCredit("100.00", "60", "USD", "USD"))

    @Test
    fun overpaymentReportsResultingCredit() {
        assertEquals("20.00", overpaymentCredit("40.00", "60.00", "USD", "USD"))
        assertEquals("60.00", overpaymentCredit("0", "60", "USD", "USD"))
        assertEquals("100", overpaymentCredit("-50", "50", "LBP", "LBP"))
    }

    @Test
    fun otherCurrencyGivesNoEstimate() = assertNull(overpaymentCredit("10.00", "60", "LBP", "USD"))

    @Test
    fun errorsAreClear() {
        val cutover = ApiHttpException(409, "x", ApiProblemDto(status = 409, code = "LEDGER_NOT_AUTHORITATIVE"))
        assertTrue("ledger cutover" in customerPaymentError(cutover))
        assertTrue("Network" in customerPaymentError(RuntimeException("boom")))
    }
}

class OpeningBalanceAllocationTest {
    private val opening = org.bayoumebytes.ledgerflow.features.customers.data.dto.OpeningBalanceDto(
        currency = "USD", direction = "DEBIT", total = "100.00", paid = "50.00", remaining = "50.00", payable = true)

    @Test
    fun defaultsToTheSmallerOfPaymentAndRemaining() {
        assertEquals("50.00", org.bayoumebytes.ledgerflow.features.payments.presentation.defaultOpeningAllocation("80", "USD", opening))
        assertEquals("30.00", org.bayoumebytes.ledgerflow.features.payments.presentation.defaultOpeningAllocation("30", "USD", opening))
        assertEquals("", org.bayoumebytes.ledgerflow.features.payments.presentation.defaultOpeningAllocation("30", "LBP", opening))
    }

    @Test
    fun blocksAmountsOverTheLimits() {
        val check = ::openingAllocationError
        assertNull(check("50.00", "USD", 6000L, opening))
        assertTrue(check("50.01", "USD", 6000L, opening) != null)
        assertTrue(check("40.00", "USD", 3000L, opening) != null)
        assertTrue(check("0", "USD", 3000L, opening) != null)
    }

    @Test
    fun requestSendsOnlyOpeningBalanceFlag() {
        val json = kotlinx.serialization.json.Json.encodeToString(
            org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentAllocationInput.toOpeningBalance("50.00"))
        assertEquals("""{"paymentAmount":"50.00","openingBalance":true}""", json)
    }
}
