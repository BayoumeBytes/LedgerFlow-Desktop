package org.example.ktckmp.app.navigation

val Pages =
    listOf(
        "Dashboard",
        "Invoices",
        "Customers",
        "Products",
        "Inventory",
        "Payments",
        "Statements",
        "Expenses",
        "Reports",
        "Settings",
    )

data class Editor(val kind: String, val id: Int = 0, val customerId: Int = 0)
