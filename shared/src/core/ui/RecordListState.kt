package org.bayoumebytes.ledgerflow.core.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import org.bayoumebytes.ledgerflow.core.model.currentDateUtc

class RecordListState {
    private val today = currentDateUtc()
    var search by mutableStateOf("")
    var filter by mutableStateOf(0)
    var paymentFilter by mutableStateOf(0)
    var customerFilter by mutableStateOf(0)
    var from by mutableStateOf(today.take(4) + "-01-01")
    var to by mutableStateOf(today)
}

@Composable
fun rememberRecordListState(): RecordListState = rememberSaveable(
    saver = listSaver(
        save = { listOf(it.search, it.filter, it.paymentFilter, it.customerFilter, it.from, it.to) },
        restore = { values -> RecordListState().apply {
            search = values[0] as String
            filter = values[1] as Int
            paymentFilter = values[2] as Int
            customerFilter = values[3] as Int
            from = values[4] as String
            to = values[5] as String
        } },
    ),
) { RecordListState() }
