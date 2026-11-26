package org.example.ktckmp.app.presentation

import androidx.lifecycle.ViewModel
import org.example.ktckmp.core.demo.DemoStore

class LedgerViewModel : ViewModel() {
    val store = DemoStore()
    val state = store.state
}
