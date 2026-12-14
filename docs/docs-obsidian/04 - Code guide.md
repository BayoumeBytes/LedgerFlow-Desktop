---
title: Code guide
tags: [ledgerflow, code, reference]
---

# Code guide

This is the practical code reference. Each entry answers three questions: what the class does, what its important functions do, and who uses it.

## `App`

Source: [`shared/src/app/App.kt`](../../shared/src/app/App.kt)

`App` is the root Compose function. It creates the shared API repositories and presentation view models, observes authentication and appearance state, and chooses the correct top-level UI.

| Function or block | What it does | Used by |
| --- | --- | --- |
| `App()` | Creates the dependency graph and renders registration, authentication, setup, or workspace | Platform launchers and Compose runtime |
| `LaunchedEffect(identityKey)` | Clears old presentation state when the signed-in user or active company changes | `App` itself |
| Auth state branch | Decides whether the app is checking session, signed out, verifying email, setting up company, or signed in | `App` itself |
| `LedgerWorkspace(...)` call | Passes session, view models, and appearance state into the signed-in application | `App` |

## `LedgerWorkspace`

Source: [`shared/src/app/navigation/LedgerWorkspace.kt`](../../shared/src/app/navigation/LedgerWorkspace.kt)

`LedgerWorkspace` is the signed-in shell. It owns navigation, the desktop sidebar, compact navigation, dialogs, page-level loading, and cross-feature refreshes.

| Function or block | What it does | Used by |
| --- | --- | --- |
| `LedgerWorkspace(...)` | Renders the shell and routes the current page to its Compose screen | `App` |
| `navigate(target)` | Opens a page, keeps one copy of the route, and restores saved page state | Sidebar and compact navigation |
| `refreshPage(manual)` | Reloads the current feature when the user refreshes | Refresh button and pull gesture |
| `refreshAfterInvoice(posted)` | Reloads invoices, customers, metrics, and stock-related data after invoice changes | Invoice actions |
| `paymentsChanged()` | Reloads payments, invoices, customers, metrics, and an open statement | Payment, allocation, and refund actions |
| `inventoryChanged()` | Reloads products, inventory, stock attention, and metrics | Inventory and credit-note return actions |

## `AuthRepository`

Source: [`AuthRepository.kt`](../../shared/src/features/auth/data/AuthRepository.kt)

`AuthRepository` implements the authentication gateway. It sends auth requests through the shared cookie client and clears the persistent session when the user signs out.

| Function | What it does | Called by |
| --- | --- | --- |
| `resendVerification(email)` | Requests another email verification code | `LoginViewModel` and registration UI |
| `verifyEmail(email, code)` | Submits a verification code | `LoginViewModel` |
| `login(identifier, password)` | Starts a server session and returns the signed-in session | `LoginViewModel` |
| `me()` | Reads the current session; returns no identity when signed out | `LoginViewModel.checkSession` |
| `logout()` | Destroys the server session | `LoginViewModel` |
| `clearSession()` | Clears the local persistent cookie store | Authentication recovery and logout |

## `StatementRepository`

Source: [`StatementRepository.kt`](../../shared/src/features/statements/data/StatementRepository.kt)

`StatementRepository` is the read layer for customer statements and all data needed to print one. It does not calculate a replacement balance.

| Function | What it does | Called by |
| --- | --- | --- |
| `getStatement(customerId, from, to, page, cutoff)` | Loads one page of the server customer ledger | `CustomerStatementPresenter`, PDF builder |
| `getCustomerBalance(customerId)` | Loads current receivables, credits, and balance summary | PDF builder |
| `getCustomerInvoices(customerId, page)` | Loads the customer's invoice pages | PDF builder |
| `getCustomerProfile(customerId)` | Loads customer-facing profile fields | PDF builder |
| `getCustomerPayments(customerId, page)` | Loads the customer's receipts | PDF builder |
| `getCompanyProfile()` | Loads the active company's presentation details | PDF builder |

## `StatementsViewModel`

Source: [`StatementsViewModel.kt`](../../shared/src/features/statements/presentation/StatementsViewModel.kt)

`StatementsViewModel` coordinates the customer picker and the selected customer's statement presenter. It is owned by the Statements tab so selection and report state survive route changes within the workspace.

| Function | What it does |
| --- | --- |
| `searchCustomers(value)` | Filters the customer picker and clears the previous statement selection |
| `selectCustomer(customer)` | Selects the customer and starts loading that customer's statement |
| `clear()` | Clears picker state and cancels the selected statement |

## `CustomerStatementPresenter`

Source: [`CustomerStatementPresenter.kt`](../../shared/src/features/statements/presentation/remote/CustomerStatementPresenter.kt)

`CustomerStatementPresenter` owns asynchronous statement state for one customer: date range, page, cutoff, loading, error, and report data.

| Function | What it does |
| --- | --- |
| `applyRange(from, to)` | Validates and loads a new date range from page one |
| `retry()` | Repeats the current failed request |
| `refresh()` | Reloads the current range and resets the server cutoff |
| `previousPage()` | Loads the previous statement page when available |
| `nextPage()` | Loads the next page when the server says one exists |
| `selectCustomer(id)` | Changes the selected customer and reloads page one |
| `clearCustomer()` | Cancels the request and clears displayed statement data |
| `cancel()` | Cancels the active request |
| `load(...)` | Private request coordinator; calls `StatementRepository.getStatement` and updates state |

## `InvoiceRepository`

Source: [`InvoiceRepository.kt`](../../shared/src/features/invoices/data/InvoiceRepository.kt)

`InvoiceRepository` is the invoice HTTP boundary. It handles list filters, draft mutations, issue/void actions, and detail reads.

| Function | What it does |
| --- | --- |
| `getInvoices(...)` | Lists invoices with filters and pagination |
| `createInvoice(request, idempotencyKey)` | Creates a draft invoice |
| `issueInvoice(invoice, idempotencyKey)` | Issues a draft using its current version |
| `updateDraft(id, request)` | Updates a draft and reloads its detail |
| `deleteDraft(id, version)` | Deletes an eligible draft with version protection |
| `voidInvoice(id, request, idempotencyKey)` | Voids an eligible issued invoice |
| `getInvoiceById(id)` | Loads invoice detail independently from list data |

Callers include invoice list/detail presenters, the create/edit route, correction flows, and `App`'s invoice view models.

## `PaymentRepository`

Source: [`PaymentRepository.kt`](../../shared/src/features/payments/data/PaymentRepository.kt)

`PaymentRepository` is the receipt and allocation HTTP boundary.

| Function | What it does |
| --- | --- |
| `list(query, page)` | Lists and filters company payments |
| `invoicePayments(invoiceId, page)` | Lists payments allocated to one invoice |
| `recordInvoicePayment(...)` | Records one or two tenders against an issued invoice |
| `detail(id)` | Loads receipt detail and allocations |
| `create(body, key)` | Records a customer receipt, optionally with allocations |
| `allocate(id, body, key)` | Applies available receipt credit to invoices |
| `allocateAvailableCreditsToInvoice(...)` | Finds eligible credits and applies them to an invoice |
| `reverseAllocation(...)` | Reverses an eligible allocation |
| `reverse(...)` | Reverses an eligible erroneous receipt |
| `corrections(id, page)` | Loads refund and reversal history |
| `eligibleInvoices(customerId)` | Loads invoices that can receive customer credit |

Callers include payment screens, payment detail, invoice detail, refund forms, statement PDF preparation, and workspace refresh callbacks.

## `SettingsRepository`

Source: [`SettingsRepository.kt`](../../shared/src/features/settings/data/SettingsRepository.kt)

`SettingsRepository` reads and updates the signed-in profile, company profile, company logo, and finance settings.

| Function | What it does |
| --- | --- |
| `getUserProfile()` / `updateUserProfile(request)` | Reads or updates the signed-in user |
| `getCompany(companyId)` / `updateCompany(...)` | Reads or updates company presentation fields |
| `getCompanyLogo(companyId)` / `updateCompanyLogo(...)` | Reads or updates the company logo |
| `getFinanceSettings(companyId)` / `updateFinanceSettings(...)` | Reads or updates currencies, locale, timezone, and stock policy |

`SettingsViewModel` calls these methods when the Settings page loads or saves.

## `ReportsRepository`

Source: [`ReportsRepository.kt`](../../shared/src/features/reports/data/ReportsRepository.kt)

`ReportsRepository` has one focused responsibility: `getReports(from, to)` requests the date-bounded company report. `ReportsViewModel` uses it for the Reports page, while `DashboardMetricsViewModel` uses it for dashboard metrics.

## How to read any other feature

1. Open `shared/src/features/<feature>/data/` to find the repository and DTOs.
2. Open `shared/src/features/<feature>/presentation/` to find the view model, presenter, and screen.
3. Find the feature's call from [`LedgerWorkspace.kt`](../../shared/src/app/navigation/LedgerWorkspace.kt).
4. Check [`openapi.json`](../../openapi.json) for the server contract before changing request fields or response assumptions.

The business explanation is in [[02 - Functionalities]]. The concrete statement example is in [[03 - Statement workflow]].
