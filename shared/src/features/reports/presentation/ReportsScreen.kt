package org.example.ktckmp.features.reports.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
fun ReportsScreen(s: DemoState) {
    val filters = rememberRecordListState()
    RecordListLayout(page = "Reports", subtitle = "A practical view of your business numbers.", filters = filters, dates = true, panelContent = false) {
        Reports(s, filters.from, filters.to)
    }
}
