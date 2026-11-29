package org.bayoumebytes.ledgerflow.app.navigation

val Pages =
    listOf(
        "Dashboard",
        "Offline workspace",
        "Invoices",
        "Customers",
        "Products",
        "Inventory",
        "Payments",
        "Credit notes",
        "Refunds",
        "Statements",
        "Expenses",
        "Reports",
        "Settings",
    )

data class Editor(val kind: String, val id: Int = 0, val customerId: Int = 0)
