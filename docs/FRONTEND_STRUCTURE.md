# Frontend structure

The shared Kotlin Multiplatform module owns the Compose UI, API repositories, and presentation state.
Android, iOS, and desktop use the same online workflows.

## Application flow

`shared/src/app/App.kt` constructs the repositories and view models. Authentication is checked against
the server before the workspace opens. `core/network/HttpClientFactory.kt` creates one Ktor client
with the platform engine, JSON support, and a persistent cookie jar. API failures are surfaced in the
owning screen; there is no offline workspace or cached-record fallback.

`app/navigation/` owns page routing and server-backed dialogs. The dashboard reads report metrics,
recent invoices, and stock alerts from server repositories. Customers, invoices, inventory, products,
payments, statements, corrections, expenses, and reports are server-backed features.

## Feature ownership

| Area | Main source paths |
| --- | --- |
| Login and registration | `features/auth/data/`, `features/auth/presentation/` |
| Customer list, profile, and editor | `features/customers/` |
| Invoice list, create, detail, and void | `features/invoices/` |
| Products and stock attention | `features/products/` |
| Product variants (per-product colors) | `features/products/data/`, `features/products/presentation/variants/` |
| Color library | `features/colors/` |
| Company members and color permissions (shown under Settings) | `features/company/` |
| Inventory and stock adjustments | `features/inventory/` |
| Payments, receipts, reversals, and refunds | `features/payments/`, `features/corrections/` |
| Customer statements | `features/statements/` |
| Expenses | `features/expenses/` |
| Reports and dashboard metrics | `features/reports/`, `features/dashboard/` |
| Company settings and profile | `features/settings/` |
| Shared UI and formatting | `core/ui/` |
| Exact decimal types | `core/model/` |
| HTTP, session cookies, API errors | `core/network/` |
| Theme and language preferences | `core/preferences/`, `app/Theme.kt` |

## Persistence

Business records are never persisted locally. Persistent cookies use the platform `SessionStore` so a
valid sign-in can be checked with the server on app launch. Theme and language preferences use
platform settings. The app does not use SQLite, local invoice drafts, offline write journals, or
background cache synchronization.

## API behavior

Feature repositories decode server DTOs and own API requests. Presentation state is exposed through
view models and collected by Compose screens. Money is retained as server-provided decimal strings
and formatted using the returned currency. Writes that support idempotency keep their request key
through safe retries; they are sent directly to the server and are not queued offline.

Quantities can have six decimal places. They use `DecimalNumber`, which keeps the exact digits and is
serialized as a JSON number.

The supplied [OpenAPI document](../openapi.json) describes the API contract. The Kotlin Toolchain
module manifests are `shared/module.yaml` and `libs.versions.toml`.
