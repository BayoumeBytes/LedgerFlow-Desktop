# Frontend source map

This project uses Kotlin Toolchain YAML. The modules are `shared`, `androidApp`, `iosApp`, and `desktopApp`. The common Kotlin source root is `shared/src`, with the package `org.example.ktckmp`. This is the role that `commonMain/kotlin` serves in a conventional Gradle project. No Gradle migration or dependency upgrades were performed.

## Where do I edit this?

All paths below are relative to the repository root.

| Change | File |
| --- | --- |
| Login UI, input fields, visibility toggle | `shared/src/features/auth/presentation/login/LoginScreen.kt` |
| Login loading, error, session restoration, logout state | `shared/src/features/auth/presentation/login/LoginViewModel.kt` and `AuthState.kt` |
| Login request JSON fields | `shared/src/features/auth/data/dto/LoginRequest.kt` |
| Login response JSON fields | `shared/src/features/auth/data/dto/LoginResponse.kt` |
| Current-user and company response fields | `shared/src/features/auth/data/dto/CurrentUser.kt` and `CompanyInfo.kt` |
| Auth URLs, request submission and response decoding | `shared/src/features/auth/data/AuthRepository.kt` |
| Dashboard metric UI | `shared/src/features/dashboard/presentation/DashboardMetricsSection.kt` |
| Dashboard report state and date ranges | `shared/src/features/dashboard/presentation/DashboardMetricsViewModel.kt` and `DashboardMetricsState.kt` |
| Reports request and response | `shared/src/features/reports/data/ReportsRepository.kt` and `data/dto/ReportsDto.kt` |
| Stock attention request and pagination | `shared/src/features/products/data/ProductRepository.kt` |
| Product list response fields | `shared/src/features/products/data/dto/ProductListItemDto.kt` and `ProductPageDto.kt` |
| Dashboard stock loading, error and UI | `shared/src/features/products/presentation/stock/` |
| Shared pagination metadata | `shared/src/core/network/PaginationDto.kt` |
| API base URL | `shared/src/core/network/ApiConfig.kt` |
| Shared HTTP plugins and singleton cookie-enabled client | `shared/src/core/network/HttpClientFactory.kt` |
| Shared API error shape and HTTP error handling | `shared/src/core/network/ApiProblemDto.kt` and `ApiHttpException.kt` |
| Cookie rules and persistence interface | `shared/src/core/network/PersistentCookiesStorage.kt` and `SessionStore.kt` |
| Invoice list UI, search and local filters | `shared/src/features/invoices/presentation/list/InvoicesScreen.kt` and `InvoiceFilters.kt` |
| Customers list UI and pagination | `shared/src/features/customers/presentation/list/CustomersScreen.kt`, `CustomerListState.kt`, and `CustomerListViewModel.kt` |
| Add customer UI, validation and submission | `shared/src/features/customers/presentation/edit/CreateCustomerRoute.kt`, `CreateCustomerState.kt`, and `CreateCustomerPresenter.kt` |
| Edit loaded customer and PATCH fields | `shared/src/features/customers/presentation/edit/EditCustomerRoute.kt`, `EditCustomerPresenter.kt`, and `data/dto/UpdateCustomerRequest.kt` |
| Create customer JSON fields and opening balance | `shared/src/features/customers/data/dto/CreateCustomerRequest.kt` |
| Customer response and requests | `shared/src/features/customers/data/dto/CustomerDto.kt`, `CustomerPageDto.kt`, and `data/CustomerRepository.kt` |
| Customer balance and related activity DTOs | `shared/src/features/customers/data/dto/CustomerBalanceDto.kt`, shared `InvoicePageDto.kt`, and `features/payments/data/dto/PaymentPageDto.kt` |
| Inventory list, local SKU/name filters and paging | `shared/src/features/inventory/presentation/list/InventoryScreen.kt`, `InventoryListState.kt`, and `InventoryViewModel.kt` |
| Inventory request bodies, balances and movements | `shared/src/features/inventory/data/InventoryRepository.kt` and `data/dto/InventoryDtos.kt` |
| Server stock adjustment form and validation | `shared/src/features/inventory/presentation/adjustment/StockAdjustmentRoute.kt`, `StockAdjustmentPresenter.kt`, and `StockAdjustmentState.kt` |
| Products tab, category filtering and local pagination | `shared/src/features/products/presentation/list/ProductsScreen.kt`, `ProductsListState.kt`, and `ProductsViewModel.kt` |
| Product POST/PATCH request fields | `shared/src/features/products/data/dto/ProductCatalogRequest.kt` |
| Product details/history and shared create/edit form | `shared/src/features/products/presentation/detail/` and `presentation/edit/ProductEditorDialog.kt`, `ProductEditorPresenter.kt`, `ProductEditorState.kt` |
| Shared searchable product selector | `shared/src/features/products/presentation/selection/` |
| Statements tab and searchable customer selection | `shared/src/features/statements/presentation/StatementsScreen.kt`, `StatementsViewModel.kt`, and `features/customers/presentation/selection/` |
| Shared statement table/date filters | `shared/src/features/statements/presentation/remote/StatementComponents.kt` |
| Payment list, range filters and pagination | `shared/src/features/payments/presentation/list/PaymentsScreen.kt`, `PaymentsListState.kt`, and `PaymentsViewModel.kt` |
| Payment request/response contracts and endpoints | `shared/src/features/payments/data/PaymentRepository.kt` and `data/dto/` |
| Receipt creation and invoice allocations | `shared/src/features/payments/presentation/record/PaymentRecordDialog.kt`, `PaymentRecordPresenter.kt`, and `PaymentRecordState.kt` |
| Receipt details, correction history and reversals | `shared/src/features/payments/presentation/detail/ServerPaymentDetailDialog.kt`, `PaymentDetailsPresenter.kt`, and `PaymentReversalDialog.kt` |
| Shared idempotency key generation | `shared/src/core/network/IdempotencyKeys.kt` |
| Remote statement request, entries and pagination | `shared/src/features/statements/data/StatementRepository.kt`, `data/dto/CustomerStatementDto.kt`, and `presentation/remote/` |
| Customer detail request state | `shared/src/features/customers/presentation/detail/CustomerDetailPresenter.kt` and `CustomerDetailState.kt` |
| Shared customer detail layout and server preview | `shared/src/features/customers/presentation/detail/CustomerProfile.kt` and `ServerCustomerDetailDialog.kt` |
| Create invoice form and submission state | `shared/src/features/invoices/presentation/edit/CreateInvoiceRoute.kt`, `CreateInvoiceState.kt`, and `CreateInvoicePresenter.kt` |
| Invoice customer/product searchable dropdowns | `shared/src/features/customers/presentation/selection/CustomerSelector.kt` and shared product picker files under `features/products/presentation/selection/` |
| Create invoice JSON and mutation endpoints | `shared/src/features/invoices/data/dto/CreateInvoiceRequest.kt` and `InvoiceRepository.kt` |
| Invoices tab pagination, loading and filters | `shared/src/features/invoices/presentation/list/InvoiceBrowserViewModel.kt`, `InvoiceBrowserState.kt`, and `data/InvoiceListQuery.kt` |
| Invoice void action and eligibility | `shared/src/features/invoices/presentation/detail/InvoiceVoidActions.kt`, `InvoiceVoidEligibility.kt`, and `data/dto/VoidInvoiceRequest.kt` |
| Invoice detail loading and response mapping | `shared/src/features/invoices/presentation/detail/InvoiceDetailPresenter.kt`, `InvoiceDetailState.kt`, and `InvoiceDetailMapping.kt` |
| Shared invoice document layout and missing-field placeholders | `shared/src/features/invoices/presentation/detail/InvoiceDocument.kt` and `ServerInvoiceDetailDialog.kt` |
| Dashboard recent invoice state | `shared/src/features/invoices/presentation/list/InvoiceListViewModel.kt` and `InvoiceListState.kt` |
| Invoice requests and response decoding | `shared/src/features/invoices/data/InvoiceRepository.kt` |
| Paginated invoice list JSON | `shared/src/features/invoices/data/dto/InvoiceListItemDto.kt` |
| v1 invoice detail JSON | `shared/src/features/invoices/data/dto/InvoiceDetailDto.kt` |
| Current server-row preview | `shared/src/features/invoices/presentation/detail/ServerInvoiceDetailDialog.kt` |
| Local demo invoice document and posting form | `shared/src/features/invoices/presentation/detail/DemoInvoiceDetail.kt` and `presentation/edit/InvoiceForm.kt` |
| Navigation, available destinations, dialogs and sidebar | `shared/src/app/navigation/` |
| ViewModel/repository construction | `shared/src/app/App.kt` |
| Other feature screens and forms | `shared/src/features/<feature>/presentation/` |
| Shared reusable UI, responsive table and list controls | `shared/src/core/ui/` |
| Theme and localization | `shared/src/app/Theme.kt`, `Localization.kt`, and `shared/composeResources/` |
| Shared in-memory demo records and behavior | `shared/src/core/demo/DemoStore.kt` and `core/model/Models.kt` |

## Data flow

Payments lists server pages of 25 using `sort=-paidAt`, from/to dates, reference, method and status. The footer sums posted receipts on the displayed page in their original currency, excluding reversed receipts. Record payment requires one issued invoice with a positive remaining balance. The form defaults to the invoice currency and accepts USD, LBP, or both. Single-currency payments use `POST /payments` with one full invoice allocation. Split payments use one idempotent request to `POST /invoices/{id}/payments`. The server applies the effective exchange rate, validates the combined balance, and posts both tenders atomically. Invoice detail reads paginated history from `GET /invoices/{id}/payments` and displays the original tender and applied invoice amount from each active allocation. Invoice details opens the same dialog with the customer and invoice selected. Customer details starts with the customer selected. Payment details shows historical allocations and supports reversing the full receipt. Successful receipt changes refresh the related lists, dashboard reports and the selected statement.

The visible server-backed tab refreshes about every 15 seconds while the app is active. Pull down on the page or use Refresh in the header to refresh it on demand. The Offline workspace uses its own manual cache sync. Dashboard stock attention refreshes on entry or on demand.

Invoices, inventory adjustments, payments, allocations, reversals, and product creation carry caller-owned Idempotency-Key headers. Customer creation and authentication do not send this header; customer creation still blocks duplicate taps while saving and after success. Ambiguous create responses keep fields locked and preserve the same key/body for retry. Authentication requests are unchanged. Date validation is shared in `core/model/DateRangeValidation.kt`.

Server invoice previews support confirmed voiding through POST `/invoices/{id}/void` with `{ version, reason }` and an Idempotency-Key. The required server `canVoid` eligibility flag is a **proposed addition to the supplied detail contract**: the provided samples do not include historical stock-deduction information. Until the backend returns `canVoid:true`, the UI hides the action. The backend must compute that flag from its historical invoice stock records, native issued status, settlements, and credit notes; current product stock policy is insufficient. The UI requires status ISSUED and canVoid true, checks a valid version, and hides the action if returned paid/credited amounts or corrections/returns indicate a conflict. Optional payment-status labels do not determine eligibility; the server flag covers native current-flow origin, original stock deductions, active settlements and issued credit notes. Conflict responses hide the action and offer a detail reload. Ambiguous errors retain the same reason/version/key for retry; no local reversal totals are calculated. Success refreshes authoritative detail, invoice lists, customer balances, reports and the selected statement snapshot. Existing demo-only void logic remains separate.

The Statements tab uses `StatementsViewModel` and the shared customer picker. Customer name search sends `GET /customers?search=...&page=1&pageSize=25` and the menu can load more matches. Selecting a customer loads the existing statement repository with required dates; changing customer/date range clears the cutoff and returns to page 1. Paging reuses the returned cutoff. `CustomerStatementContent` and `StatementDateFilters` are shared with the customer-detail statement dialog. Monetary strings and running balances are rendered exactly as returned, with existing USD/LBP formatting. Optional source/transaction metadata in statement entries is typed without introducing accounting calculations. Selection/report state survives tab navigation and clears on logout. Missing fields use a dash.

Inventory fetches every `/products` page with `includeArchived=true` and uses 25-row local pages. Search covers name and SKU across the entire loaded catalog; All, Low stock and Archived filters do not issue unsupported search parameters. Detail dialogs fetch `/products/{id}`, `/inventory/products/{id}`, and paginated `/inventory/products/{id}/movements`. Catalog edits PATCH `/products/{id}` with decimal-string prices; stock is excluded. Adjustment uses the shared product selector (active, stock-tracked products only), `/inventory/reasons`, and a fresh stock read. POST `/inventory/adjustments` sends a signed whole-number change, supported reason, optional notes, expectedQuantity, and an Idempotency-Key. Local validation mirrors basic server input constraints. Ambiguous responses lock the same payload/key for retry; rejected requests preserve input. Saves refresh inventory, detail history, stock attention and valuation reports. Products now uses the same server catalog and product detail/edit flows as Inventory and dashboard stock alerts. Add product POSTs `/products` through the shared editor; existing records PATCH `/products/{id}`. `ProductCatalogRequest` is shared because both forms send the same editable catalog fields. Required inputs are name and unit price; the new form defaults currency to USD and unit to piece. SKU is omitted when blank, while blank cost/category/threshold are nullable. Prices remain exact decimal strings. Product creation returns to page 1 and refreshes Products, Inventory, dashboard stock alerts, and reports. Local category/name/SKU filters apply across all loaded catalog pages, including archived products.

Remote customer statements require from/to dates and default to the current UTC month through today. The statement uses exact server-provided opening/closing balances, debit/credit totals, and running balances; no client accounting is performed. Requests carry the returned cutoff across pages of 25 to keep a stable snapshot. DataTable adapts to the existing mobile card presentation. Loading/errors and retries are supported, and requests are cancelled on dialog dismissal. No statement request is made before View statement is opened.

New invoices use `CreateInvoiceRoute` with form-scoped presentation state and the shared cookie client. Customer search is debounced and requests 25 records per server page using `search`. The shared product picker caches all catalog pages and searches name/SKU locally, displaying 25 matches at a time with a final Load more action. Product requests only send page, pageSize and includeArchived, matching the supplied controller contract. Quantities and per-item discount/tax percentages stay decimal strings. Catalogue price is shown as reference; the request leaves pricing/totals to the server and prevents mixing product currencies. Save draft posts the supplied body to `/invoices`; Post invoice then posts `{ version }` to `/invoices/{id}/issue`. Each operation has an idempotency key. Lost responses retain the same payload/key for retry, and a failed issue reuses the created draft. Fields and modal dismissal are disabled during submission; an ambiguous response keeps fields locked for retry. Successful mutations refresh invoice lists/report totals and posted stock alerts. Request DTOs contain UUIDs and never enter the integer-ID demo store.

Customers loads `/customers?page=1&pageSize=20` using the existing shared cookie client. Its Current balance column reads the optional `currentBalance.amount/currency` object directly from each list row, avoiding per-row balance requests. Tax ID and Notes are not shown in the customer detail dialog. Its ViewModel retains page/search state and clears it on logout. The endpoint only accepts pagination, so name/email/phone search is explicitly scoped to the current page. Opening a customer fetches `/customers/{id}` with a dialog-scoped presenter, loading/retry states, and cancellation on dismissal. List rows and detail responses reuse `CustomerDto` because their profile shape is identical. Profile, balance, related invoices, and related payments load independently. Balance uses `summary.importedOpeningNet` and `summary.netBalance` in the returned accounting currency. Activity reads request page 1 with page size 5. Profile details reuse the demo profile layout; address line and city are combined, and missing fields display `—`; balance amounts that are null/missing/zero display `0`. View statement opens the remote statement dialog on demand. Edit customer reuses the loaded profile (no GET on edit), hides opening balance, and sends editable profile fields to `PATCH /customers/{id}`. Explicit null clears optional email/address/city fields. The returned profile updates the open dialog and refreshes the customer list. New invoice opens the same create form as the Invoices tab with the loaded customer preselected; both save/post endpoints remain shared. Success refreshes customer balances/activity, lists, dashboard reports and posted stock alerts. Record payment opens the shared dialog with the customer selected. Add customer now sends `POST /customers` using `CreateCustomerRequest`; name/phone are required and blank optional email is omitted; optional opening balance uses exact decimal strings, USD/LBP, and DEBIT (customer owes us) or CREDIT (we owe customer). Empty effective date/reference/notes are omitted so the server can apply defaults. Validation and server failures preserve the form; saving disables duplicate taps and modal dismissal. On success, page 1 of the customer list and reports refresh. Existing local demo profile editing remains separate.

The Invoices tab requests server pages of 10 through `InvoiceBrowserViewModel`; dashboard recent invoices retain their independent five-row state. Lifecycle, payment, overdue, invoice-number, customer-name, and issue-date filters go to the server and reset to page 1. Search is debounced. Empty date filters include all dates. The tab and dashboard share the API invoice preview. Clicking a row fetches `/invoices/{id}` through a dialog-scoped presenter with loading, retry, and cancellation. `InvoiceDetailDto` has typed company/customer snapshots, dates, items, corrections, notes, and totals from the supplied response. `InvoiceDetailMapping` fills the shared `InvoiceDocument` layout from the detail response, preserving exact server totals. Item amount uses the supplied `amount`, then `subtotal`, then `total` as fallbacks. Account summary values come from `customerAccount` in its `accountingCurrency`: `previousBalanceAtIssue` uses 0 for null/missing/zero; `currentBalance` displays the returned amount and stays a dash if missing. Payment terms remain absent. Previewing never mutates demo records. New invoice now opens the server creation flow; editing existing local demo drafts retains the demo editor.

Dashboard metrics load `/reports` with UTC year-to-date dates by default; the period selector also supports this month and the last seven days. Sales, collections, and expenses display server decimal strings separately for each currency. The operational report has no outstanding-balance field, so that card displays an unavailable explanation. It is not calculated from period sales or payments. The sales chart and some quick actions remain demo behavior; New invoice creates server records.

`app/App.kt` constructs the existing ViewModels with repositories through constructor injection. Remote repositories receive `ApiClient.httpClient`. The shared client keeps the existing JSON settings and the same `PersistentCookiesStorage` and platform `SessionStore` implementations. Feature DTOs describe JSON contracts. Repositories decode them. Presentation ViewModels expose StateFlow. Screens collect state and emit callbacks.

Dashboard stock attention loads `/products` through `ProductRepository` and `StockAttentionViewModel`. Because the endpoint has no low-stock query filter, it scans all pages and retains active, stock-tracked products with the server-provided `isLowStock` flag. Selecting a row opens the server product detail dialog with edit and adjustment actions. Products, Inventory, and Customers use their API flows described above. Remaining unconnected screens continue using the shared in-memory demo store. Their presentation code now lives under the owning feature. API repositories and DTOs have only been created for the integrations that exist. Filters use a shared saveable `RecordListState`, instantiated independently by each record screen. Form state remains beside each feature's form composable.

## API contract verification

The available references were read from the adjacent server project without starting or connecting to it:

- `../Invoice_Maker_and_INV_Management/server/docs/api-reference.md`
- `../Invoice_Maker_and_INV_Management/server/docs/openapi.json`, LedgerFlow API 1.0.0

The checked-in frontend and v1 reference differ. Existing request routes and legacy DTOs were retained to avoid silently changing the deployed integration.

| Existing integration | v1 reference | Treatment |
| --- | --- | --- |
| `POST /auth/login` decodes `{ message }` | Login returns `{ user, activeCompany }` | Keep `LoginResponse`; verify against deployed server before migrating. The existing email/password request is allowed by v1. |
| `GET /user/me` decodes `FullName`, `username`, nullable `company` | `GET /auth/session` returns Session; `GET /users/me` returns UserProfile | Keep current user response and field casing, flagged for verification. |
| `GET /invoices?page=1&pageSize=5&sort=-issueDate` | Returns `{ data, pagination }` | `InvoicePageDto` decodes the envelope. `InvoiceListItemDto` matches the supplied v1 response sample. Pagination metadata stays in `InvoiceListState`. |
| Empty detail-request stub | `GET /invoices/{invoiceId}` returns Invoice | Detail DTO and repository read method now use the separate v1 contract. This method is now invoked when a list or dashboard invoice is opened. The DTO and document mapper follow the supplied expanded response; runtime verification has not been performed. |
| Ad hoc HTTP exceptions | `application/problem+json` | Centralized `ApiProblemDto` and an error decoder, with fallback for legacy errors and the existing UI messages. |

The v1 detail schema specifies decimal strings for all money, percentages, and quantities. DTOs retain these strings and server-provided totals. Optional properties have nullable defaults. Snapshot fields whose shape is unspecified in OpenAPI remain `JsonObject` rather than invented typed properties. Invoice list money uses the decimal strings and per-record currency returned by the server. Rendering selects the record's currency without combining currencies or inventing an exchange rate. Shared demo money remains integer cents.

A message-only login response is deliberately not renamed to `SessionDto`: it is a different API contract. Session response migration should update the repository, DTO and consumers together.

## Move summary

- Root `App.kt` moved to `app/App.kt`; workspace, sidebar, destinations and dialog routing moved to `app/navigation`.
- `AuthApi` renamed to `AuthRepository`; `AuthViewModel` renamed to `LoginViewModel`; login UI moved to `presentation/login`. Auth request/response DTOs and auth state were extracted into separate files.
- HTTP-client construction moved out of `ApiConfig` into `HttpClientFactory.kt`.
- `InvoiceApi` renamed to `InvoiceRepository`; `InvoiceViewModel` and `InvoiceUiState` renamed to `InvoiceListViewModel` and `InvoiceListState`; `InvoiceDto` renamed to `InvoiceListItemDto`.
- `records/RecordsScreen.kt`, `Editors.kt`, and `Details.kt` split into the owning features. Shared list layout and saved filter state remain reusable UI machinery.
- Payment form moved out of the invoice feature. Settings and dashboard moved under their presentation folders.
- The demo store's ViewModel moved to `app/presentation/LedgerViewModel.kt`.
- Android, iOS and desktop entry points import the relocated `app.App`. Platform cookie-storage code stays in its existing platform source sets.

## Existing source inconsistencies handled

The supplied baseline contained a malformed, unused server invoice document overload with invalid tokens and unresolved demo-store calls. `LedgerWorkspace` also called an undeclared `ServerInvoiceDetailDialog`. The new invoice-owned dialog uses the existing compact preview fields from Dashboard and the already-loaded list summary. It does not add unsupported payment or void requests. The intended full v1 document is a separate integration step.

The demo formatter declared a String parameter while performing Long arithmetic. Its original Long-cent signature was restored. Remote amounts use exact string display in the invoice presentation layer. An unreachable duplicate session-failure branch was removed while retaining the first branch's behavior.

## Validation

Per the requested constraint, no Kotlin build, compilation, application launch, Compose MCP session, or executable Kotlin tests were run.

Static validation parsed 79 Kotlin files across common and platform sources/tests, checked local package imports, compared ten moved composable bodies with the original source, checked that existing common test files are unchanged, and confirmed that both remote repositories are injected with the single shared client. Existing common/platform tests remain in their original test source sets.

Desktop JVM, Android and iOS compilation, test execution, rendered appearance, and navigation interactions remain unverified. Windows packaging was not attempted. Dependency and module YAML files were retained.

## Common source tree

```text
shared/src/
├── app/
│   ├── navigation/
│   │   ├── Destinations.kt
│   │   ├── DetailDialog.kt
│   │   ├── EditorDialog.kt
│   │   ├── LedgerWorkspace.kt
│   │   ├── RecordDestination.kt
│   │   └── Sidebar.kt
│   ├── presentation/
│   │   └── LedgerViewModel.kt
│   ├── App.kt
│   ├── Localization.kt
│   └── Theme.kt
├── core/
│   ├── demo/
│   │   └── DemoStore.kt
│   ├── model/
│   │   ├── DateRangeValidation.kt
│   │   └── Models.kt
│   ├── network/
│   │   ├── ApiConfig.kt
│   │   ├── ApiHttpException.kt
│   │   ├── ApiProblemDto.kt
│   │   ├── HttpClientFactory.kt
│   │   ├── IdempotencyKeys.kt
│   │   ├── PaginationDto.kt
│   │   ├── PersistentCookiesStorage.kt
│   │   └── SessionStore.kt
│   └── ui/
│       ├── ApiMoneyFormatting.kt
│       ├── Components.kt
│       ├── RecordCountLabel.kt
│       ├── RecordListLayout.kt
│       ├── RecordListState.kt
│       └── RecordValueFormatting.kt
├── features/
│   ├── auth/
│   │   ├── data/
│   │   │   ├── dto/
│   │   │   │   ├── ActiveCompanyDto.kt
│   │   │   │   ├── CompanyInfo.kt
│   │   │   │   ├── CurrentUser.kt
│   │   │   │   ├── LoginRequest.kt
│   │   │   │   ├── LoginResponse.kt
│   │   │   │   └── User.kt
│   │   │   ├── AuthExceptions.kt
│   │   │   └── AuthRepository.kt
│   │   └── presentation/
│   │       └── login/
│   │           ├── AuthState.kt
│   │           ├── LoginScreen.kt
│   │           └── LoginViewModel.kt
│   ├── customers/
│   │   ├── data/
│   │   │   ├── dto/
│   │   │   │   ├── CreateCustomerRequest.kt
│   │   │   │   ├── CustomerBalanceDto.kt
│   │   │   │   ├── CustomerDto.kt
│   │   │   │   ├── CustomerPageDto.kt
│   │   │   │   └── UpdateCustomerRequest.kt
│   │   │   └── CustomerRepository.kt
│   │   └── presentation/
│   │       ├── detail/
│   │       │   ├── CustomerDetail.kt
│   │       │   ├── CustomerDetailPresenter.kt
│   │       │   ├── CustomerDetailState.kt
│   │       │   ├── CustomerProfile.kt
│   │       │   └── ServerCustomerDetailDialog.kt
│   │       ├── edit/
│   │       │   ├── CreateCustomerPresenter.kt
│   │       │   ├── CreateCustomerRoute.kt
│   │       │   ├── CreateCustomerState.kt
│   │       │   ├── CustomerForm.kt
│   │       │   ├── EditCustomerPresenter.kt
│   │       │   └── EditCustomerRoute.kt
│   │       ├── list/
│   │       │   ├── CustomerListState.kt
│   │       │   ├── CustomerListViewModel.kt
│   │       │   └── CustomersScreen.kt
│   │       ├── selection/
│   │       │   ├── CustomerPicker.kt
│   │       │   ├── CustomerPickerState.kt
│   │       │   └── CustomerSelector.kt
│   │       └── CustomerDisplayValues.kt
│   ├── dashboard/
│   │   └── presentation/
│   │       ├── DashboardMetricsSection.kt
│   │       ├── DashboardMetricsState.kt
│   │       ├── DashboardMetricsViewModel.kt
│   │       └── DashboardScreen.kt
│   ├── expenses/
│   │   └── presentation/
│   │       ├── edit/
│   │       │   └── ExpenseForm.kt
│   │       └── list/
│   │           └── ExpensesScreen.kt
│   ├── inventory/
│   │   ├── data/
│   │   │   ├── dto/
│   │   │   │   └── InventoryDtos.kt
│   │   │   └── InventoryRepository.kt
│   │   └── presentation/
│   │       ├── adjustment/
│   │       │   ├── StockAdjustmentForm.kt
│   │       │   ├── StockAdjustmentPresenter.kt
│   │       │   ├── StockAdjustmentRoute.kt
│   │       │   └── StockAdjustmentState.kt
│   │       └── list/
│   │           ├── InventoryListState.kt
│   │           ├── InventoryScreen.kt
│   │           └── InventoryViewModel.kt
│   ├── invoices/
│   │   ├── data/
│   │   │   ├── dto/
│   │   │   │   ├── CreateInvoiceRequest.kt
│   │   │   │   ├── InvoiceDetailDto.kt
│   │   │   │   ├── InvoiceListItemDto.kt
│   │   │   │   ├── InvoicePageDto.kt
│   │   │   │   └── VoidInvoiceRequest.kt
│   │   │   ├── InvoiceListQuery.kt
│   │   │   └── InvoiceRepository.kt
│   │   └── presentation/
│   │       ├── detail/
│   │       │   ├── DemoInvoiceDetail.kt
│   │       │   ├── InvoiceDetailMapping.kt
│   │       │   ├── InvoiceDetailPresenter.kt
│   │       │   ├── InvoiceDetailState.kt
│   │       │   ├── InvoiceDocument.kt
│   │       │   ├── InvoiceVoidActions.kt
│   │       │   ├── InvoiceVoidEligibility.kt
│   │       │   └── ServerInvoiceDetailDialog.kt
│   │       ├── edit/
│   │       │   ├── CreateInvoicePresenter.kt
│   │       │   ├── CreateInvoiceRoute.kt
│   │       │   ├── CreateInvoiceState.kt
│   │       │   ├── InvoiceForm.kt
│   │       │   ├── InvoiceTotalsPreview.kt
│   │       │   └── LineDraft.kt
│   │       ├── list/
│   │       │   ├── InvoiceBrowserState.kt
│   │       │   ├── InvoiceBrowserViewModel.kt
│   │       │   ├── InvoiceFilters.kt
│   │       │   ├── InvoiceListState.kt
│   │       │   ├── InvoiceListViewModel.kt
│   │       │   └── InvoicesScreen.kt
│   │       └── InvoiceLabels.kt
│   ├── payments/
│   │   ├── data/
│   │   │   ├── dto/
│   │   │   │   ├── PaymentDetailDto.kt
│   │   │   │   ├── PaymentPageDto.kt
│   │   │   │   └── PaymentRequests.kt
│   │   │   ├── PaymentListQuery.kt
│   │   │   └── PaymentRepository.kt
│   │   └── presentation/
│   │       ├── detail/
│   │       │   ├── PaymentDetail.kt
│   │       │   ├── PaymentDetailsPresenter.kt
│   │       │   ├── PaymentDetailsState.kt
│   │       │   ├── PaymentReversalDialog.kt
│   │       │   └── ServerPaymentDetailDialog.kt
│   │       ├── list/
│   │       │   ├── PaymentsListState.kt
│   │       │   ├── PaymentsScreen.kt
│   │       │   └── PaymentsViewModel.kt
│   │       ├── record/
│   │       │   ├── PaymentForm.kt
│   │       │   ├── PaymentRecordDialog.kt
│   │       │   ├── PaymentRecordPresenter.kt
│   │       │   └── PaymentRecordState.kt
│   │       └── PaymentFormatting.kt
│   ├── products/
│   │   ├── data/
│   │   │   ├── dto/
│   │   │   │   ├── ProductCatalogRequest.kt
│   │   │   │   ├── ProductListItemDto.kt
│   │   │   │   └── ProductPageDto.kt
│   │   │   └── ProductRepository.kt
│   │   └── presentation/
│   │       ├── detail/
│   │       │   ├── ProductDetail.kt
│   │       │   ├── ProductDetailPresenter.kt
│   │       │   ├── ProductDetailState.kt
│   │       │   └── ServerProductDetailDialog.kt
│   │       ├── edit/
│   │       │   ├── ProductEditorDialog.kt
│   │       │   ├── ProductEditorPresenter.kt
│   │       │   ├── ProductEditorState.kt
│   │       │   └── ProductForm.kt
│   │       ├── list/
│   │       │   ├── ProductsListState.kt
│   │       │   ├── ProductsScreen.kt
│   │       │   └── ProductsViewModel.kt
│   │       ├── selection/
│   │       │   ├── ProductPicker.kt
│   │       │   ├── ProductPickerState.kt
│   │       │   └── ProductSelector.kt
│   │       └── stock/
│   │           ├── StockAttentionSection.kt
│   │           ├── StockAttentionState.kt
│   │           └── StockAttentionViewModel.kt
│   ├── reports/
│   │   ├── data/
│   │   │   ├── dto/
│   │   │   │   └── ReportsDto.kt
│   │   │   └── ReportsRepository.kt
│   │   └── presentation/
│   │       ├── ReportsContent.kt
│   │       └── ReportsScreen.kt
│   ├── settings/
│   │   └── presentation/
│   │       └── SettingsScreen.kt
│   └── statements/
│       ├── data/
│       │   ├── dto/
│       │   │   └── CustomerStatementDto.kt
│       │   └── StatementRepository.kt
│       └── presentation/
│           ├── remote/
│           │   ├── CustomerStatementPresenter.kt
│           │   ├── CustomerStatementRoute.kt
│           │   ├── CustomerStatementState.kt
│           │   └── StatementComponents.kt
│           ├── StatementContent.kt
│           ├── StatementsScreen.kt
│           └── StatementsViewModel.kt
└── Platform.kt
```

Platform-specific session implementations remain in `shared/src@android`, `shared/src@ios`, and `shared/src@jvm`. Entry points remain in `androidApp/src`, `iosApp/src`, and `desktopApp/src`.
