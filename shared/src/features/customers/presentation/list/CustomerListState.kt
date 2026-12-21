package org.bayoumebytes.ledgerflow.features.customers.presentation.list

import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

data class CustomerListState(
    val loading: Boolean = true,
    val customers: List<CustomerDto> = emptyList(),
    val pagination: PaginationDto? = null,
    val requestedPage: Int = 1,
    val search: String = "",
    val error: String? = null,
    /** Customers with an archive or restore request in flight; their action button is disabled. */
    val busyIds: Set<String> = emptySet(),
    /** The last archive or restore failure; the row stays in the list. */
    val actionError: String? = null,
) {
    /** The endpoint supports pagination only, so search applies to the loaded page. */
    val visibleCustomers: List<CustomerDto>
        get() {
            val query = search.trim()
            if (query.isEmpty()) return customers
            return customers.filter { customer ->
                listOfNotNull(customer.name, customer.email, customer.phone)
                    .any { it.contains(query, ignoreCase = true) }
            }
        }
}
