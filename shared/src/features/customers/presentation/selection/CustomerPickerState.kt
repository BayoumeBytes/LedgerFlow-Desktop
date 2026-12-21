package org.bayoumebytes.ledgerflow.features.customers.presentation.selection

import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

data class CustomerPickerState(
    val input: String = "",
    val search: String = "",
    val customers: List<CustomerDto> = emptyList(),
    val selected: CustomerDto? = null,
    val pagination: PaginationDto? = null,
    val loading: Boolean = false,
    val error: String? = null,
    /** The server refused a write with "customer is archived" for the selected customer. */
    val archivedConflict: Boolean = false,
    val restoring: Boolean = false,
    val restoreError: String? = null,
) {
    /** The selected customer is archived, as loaded or as reported by a refused write. */
    val selectedArchived: Boolean get() = selected?.isArchived == true || archivedConflict && selected != null
}
