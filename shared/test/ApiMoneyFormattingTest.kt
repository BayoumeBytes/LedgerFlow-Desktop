package org.bayoumebytes.ledgerflow.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display

class ApiMoneyFormattingTest {
    @Test
    fun lbpUsesGroupingWithoutDecimalsOrSpace() {
        assertEquals("3,000,000LBP", "3000000.00".display("LBP"))
        assertEquals("3,000LBP", "3000.00".display("LBP"))
        assertEquals("0LBP", "0.00".display("LBP"))
        assertEquals("3,000LBP", "3000.99".display("LBP"))
        assertEquals("-3,000LBP", "-3000.50".display("LBP"))
    }

    @Test
    fun formattingDoesNotRequireNumericConversionOrChangeApiStrings() {
        val amount = "123456789012345678901234.99"
        assertEquals("123,456,789,012,345,678,901,234LBP", amount.display("LBP"))
        assertEquals("123456789012345678901234.99", amount)
        assertEquals("$3000.00", "3000.00".display("USD"))
    }
}
