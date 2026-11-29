package org.bayoumebytes.ledgerflow.app.presentation

import androidx.lifecycle.ViewModel
import org.bayoumebytes.ledgerflow.core.demo.DemoStore

class LedgerViewModel : ViewModel() {
    val store = DemoStore()
    val state = store.state
}
