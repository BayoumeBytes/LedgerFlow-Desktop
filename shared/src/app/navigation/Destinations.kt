package org.bayoumebytes.ledgerflow.app.navigation

val Pages =
    listOf(
        "Dashboard",
        "Invoices",
        "Customers",
        "Products",
        "Inventory",
        "Colors",
        "Payments",
        "Credit notes",
        "Refunds",
        "Statements",
        "Expenses",
        "Reports",
    )

data class Editor(val kind: String)
