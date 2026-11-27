package org.example.ktckmp.features.statements.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.example.ktckmp.features.customers.data.CustomerRepository
import org.example.ktckmp.features.customers.data.dto.CustomerDto
import org.example.ktckmp.features.customers.presentation.selection.CustomerPicker
import org.example.ktckmp.features.statements.data.StatementRepository
import org.example.ktckmp.features.statements.presentation.remote.CustomerStatementPresenter

/** Tab-owned selection and report state survives navigation and is cleared on logout. */
class StatementsViewModel(customers: CustomerRepository, statements: StatementRepository) : ViewModel() {
    val customerPicker = CustomerPicker(customers, viewModelScope)
    val statement = CustomerStatementPresenter(statements, null, viewModelScope)

    fun searchCustomers(value: String) {
        customerPicker.search(value)
        statement.clearCustomer()
    }

    fun selectCustomer(customer: CustomerDto) {
        customerPicker.select(customer)
        statement.selectCustomer(customer.id)
    }

    fun clear() { customerPicker.clear(); statement.clearCustomer() }
}
