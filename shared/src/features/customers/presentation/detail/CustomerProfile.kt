package org.bayoumebytes.ledgerflow.features.customers.presentation.detail

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.app.L

/** Shared profile layout; unavailable server balances are unknown rather than zero. */
@Composable
internal fun CustomerProfile(
    name: String, email: String, phone: String, address: String,
    openingBalance: String = "—", currentBalance: String = "—",
    showBalances: Boolean = true,
) {
    Text(L(name), style = MaterialTheme.typography.headlineSmall.merge(RecordTextStyle), fontWeight = FontWeight.SemiBold)
    InfoRow("Email", email)
    InfoRow("Phone", phone)
    InfoRow("Address", address)
    if (showBalances) Panel {
        InfoRow("Opening balance", openingBalance)
        InfoRow("Current balance · الرصيد الحالي", currentBalance, true)
    }
}
