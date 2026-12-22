package org.bayoumebytes.ledgerflow.features.statements.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPicker
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository
import org.bayoumebytes.ledgerflow.features.statements.presentation.remote.CustomerStatementPresenter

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

    fun clear() { customerPicker.clear(); statement.clearCustomer(); statement.setIncludeVoided(false) }
}
