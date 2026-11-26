package org.example.ktckmp.features.statements.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
fun StatementsScreen(s: DemoState) {
    val filters = rememberRecordListState()
    RecordListLayout(page = "Statements", subtitle = "Account statement · كشف حساب", filters = filters, dates = true, panelContent = false) {
        Statement(s, filters.from, filters.to)
    }
}
