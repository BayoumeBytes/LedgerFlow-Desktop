package org.bayoumebytes.ledgerflow.features.customers.presentation.detail

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.app.L

/** Shared profile layout; unavailable server balances are unknown rather than zero. */
@Composable
internal fun CustomerProfile(
    name: String, email: String, phone: String, address: String,
    openingBalance: String = "—", currentBalance: String = "—",
    showBalances: Boolean = true,
    editCustomer: (() -> Unit)? = null,
) {
    val editDescription = if (editCustomer != null) L("Edit customer") else null
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            L(name),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall.merge(RecordTextStyle),
            fontWeight = FontWeight.SemiBold,
        )
        if (editCustomer != null) {
            IconButton(
                onClick = editCustomer,
                modifier = Modifier.semantics {
                    contentDescription = editDescription.orEmpty()
                },
            ) {
                Glyph("Edit", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    InfoRow("Email", email)
    InfoRow("Phone", phone)
    InfoRow("Address", address)
    if (showBalances) Panel {
        InfoRow("Opening balance", openingBalance)
        InfoRow("Current balance · الرصيد الحالي", currentBalance, true)
    }
}
