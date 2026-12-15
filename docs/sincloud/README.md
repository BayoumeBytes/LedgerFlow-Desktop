# SinCloud comparison

Assessment date: 2026-12-15  
Target: [demo.sincloud.app](https://demo.sincloud.app/)  
Entry path: **Try as the owner**

The public product page was also reviewed: [sincloud.app/pos](https://sincloud.app/pos/). Items in the section marked “public-page claim” below come from SinCloud’s product description and were not all independently exercised in the demo.

## Executive summary

SinCloud is a café-oriented point-of-sale system with an owner back office. For this project, only the reusable back-office concepts are relevant. Café-specific and till-operation workflows are intentionally excluded below. The reusable areas are catalogue, stock, cash-control, contacts, accounting, staff, printers, settings, language, and theme.

The current application is stronger in accounting-style business records: invoices, invoice payments, customer balances/statements, expenses, products, inventory adjustments, reports, corrections, PDF printing, authentication, and company settings. The remaining comparison focuses on back-office capabilities that could apply to retail, wholesale, supermarkets, and trade businesses.

## What was observed in SinCloud

### Entry and roles

- Demo landing page with English/Arabic language selection and light/dark theme selection.
- Separate **Try as the owner** and **Try as a cashier** entry points.
- Owner session identified as `Demo Owner · Administrator`.
- Demo data is explicitly reset at 12:00 AM.
- Owner session has a back-office return action, a register selector (`BOX-000001`), language, theme, and sign-out controls.

### Point of sale

- The demo contains café product categories and register-oriented screens, but these are outside the scope of the current application.

### Cash operations

- Back-office sections observed for Cash Boxes, Safe, and Expenses.

### Catalogue, stock, and contacts

- Items/products, categories, deliveries, and stock adjustments.
- Customers and suppliers.
- The POS product cards expose category and selling price directly for fast service.

### Accounting and administration

- Reports, Financial Statements, Chart of Accounts, and Journal Entries.
- People management.
- Printers configuration.
- General settings and a dedicated language settings area.
- Arabic/English and theme controls are available in the owner shell.

### Additional capabilities advertised on the public POS page

- Lebanese pounds and dollars shown in the product description as supported currencies.
- Payment by cash, card, or customer account/tab, plus returns and refunds.
- 58 mm and 80 mm receipt-printer support.
- More granular roles: owner, cashier, master cashier, and accountant.
- Double-entry accounting, profit and loss, balance sheet, VAT report, item margin from real cost, and accountant export.
- Offline selling when the internet drops, shop-local server deployment, multiple tills on one server, and an optional cloud copy.

## Current application inventory

The repository currently contains these feature areas under `shared/src/features/`:

- Authentication: sign in, registration, email verification, company setup.
- Dashboard with period selection, quick actions, recent invoices, and metrics.
- Invoices: browsing, creation/editing, detail, payment history, credit notes, and refunds.
- Payments: collection records and payment detail/recording.
- Customers: list, creation/editing, detail, balances, and customer statements.
- Products and inventory: product catalogue, product editing/detail, stock view, movement history, and stock adjustments.
- Expenses, reports, financial statements, and corrections.
- PDF document generation/printing for invoices and statements.
- Company/user profile and finance settings, plus Arabic and theme preferences.

Evidence in the code includes `shared/src/app/navigation/LedgerWorkspace.kt`, the feature screen files under `shared/src/features/`, `shared/src/features/reports/data/ReportsRepository.kt`, `shared/src/features/inventory/data/InventoryRepository.kt`, and `shared/src/features/printing/PrintDocuments.kt`.

## Feature comparison

| Capability                      | SinCloud                                                                                | Current application                                                                                | Status                        |
| ------------------------------- | --------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------- | ----------------------------- |
| Owner/cashier roles             | Owner and cashier demo entry paths                                                      | Authenticated user/company roles exist; no cashier POS mode observed                               | Partial                       |
| Cash boxes/registers            | Register selector and Cash Boxes section                                                | No cash-box/register feature found                                                                 | Missing                       |
| Safe/cash movements             | Safe section in owner back office                                                       | Expenses/payments exist; no safe/cash movement ledger found                                        | Missing                       |
| Expenses                        | Dedicated expense area                                                                  | Dedicated expense list/create flow exists                                                          | Implemented                   |
| Inventory and stock adjustments | Catalogue, deliveries, stock adjustments                                                | Products, inventory, movements, and adjustments exist                                              | Implemented / different UX    |
| Customers                       | Customer management                                                                     | Customer management, balances, and statements exist                                                | Implemented                   |
| Suppliers                       | Supplier management                                                                     | No supplier feature found in the current feature tree                                              | Missing                       |
| Reports                         | Reports and sales/profit figures                                                        | Reports with sales, receivables, expenses, and inventory valuation                                 | Implemented / different scope |
| Financial statements            | Financial Statements                                                                    | Statements feature exists                                                                          | Implemented                   |
| Chart of accounts               | Chart of Accounts                                                                       | No chart-of-accounts screen found                                                                  | Missing                       |
| Journal entries                 | Journal Entries                                                                         | No journal-entry screen found                                                                      | Missing                       |
| People/staff                    | People section                                                                          | User/auth data exists, but no people-management screen found                                       | Partial                       |
| Printers                        | Printers section                                                                        | PDF generation exists; no printer-management screen found                                          | Partial                       |
| Language                        | English/Arabic and language settings                                                    | Arabic preference and localized UI exist                                                           | Implemented                   |
| Theme                           | Theme switcher                                                                          | Theme preference exists                                                                            | Implemented                   |
| Dual-currency operations        | L.L. and USD support (public-page claim)                                                | Multi-currency accounting values exist                                                             | Partial                       |
| Customer tabs and refunds       | Cash/card/customer account, returns/refunds (public-page claims)                        | Invoice payments and corrections exist, but no POS tab/refund flow found                           | Partial                       |
| Stock operations                | Low-stock warnings, counts, waste, expiry (public-page claims)                          | Inventory and adjustments exist; these specific workflows were not found                           | Partial                       |
| Accounting depth                | Double-entry, P&L, balance sheet, VAT, margins, accountant export (public-page claims)  | Reports/statements exist; no chart/journal/P&L/VAT/export coverage found as a unified POS workflow | Partial                       |
| Offline/multi-till deployment   | Offline selling, local server, multiple tills, optional cloud copy (public-page claims) | No offline queue, local-server, multi-till, or cloud-sync behavior found                           | Missing                       |

## Features not implemented or not evidenced in the current application

These are the clearest gaps relative to the owner experience observed:

1. **Cash control**: cash boxes/registers, safe, cash movements, opening/closing balances, and reconciliation.
2. **Supplier management and delivery receiving**: the current app has products and inventory adjustments but no supplier screen or delivery workflow identified.
3. **Chart of accounts and journal entries**: the current app has reports/statements but no corresponding navigation/screens in the inspected feature tree.
4. **People/staff administration**: user authentication exists, but a people-management UI and cashier permissions workflow were not found.
5. **Printer administration**: invoice/statement PDFs are generated, but printer setup/routing is not represented as a feature.
6. **Lebanon-specific currency configuration**: multi-currency accounting exists, but Lebanon-specific currency configuration and reporting are not evidenced.
7. **Offline deployment**: local-server operation and optional cloud copy are not evidenced.

## Prioritized implementation recommendation

If the goal is to reuse the relevant SinCloud back-office ideas, prioritize:

1. Supplier and delivery management.
2. Cash-box and safe movements/reconciliation.
3. Chart of accounts and journal entries.
4. People and role administration.
5. Printer configuration and document routing.
6. Offline/local deployment only if it fits the intended business environment.

The existing product, inventory, customer, payment, reporting, and printing repositories are useful foundations for the business-management scope.

## Scope and limitations

This is an observed-feature comparison, not a source-code audit of SinCloud. The demo was exercised in a fresh headless Chromium session through **Try as the owner** and Back office. The public POS page was separately inspected for advertised capabilities. Public-page claims such as offline mode and printer widths should be validated in a real deployment before being treated as confirmed runtime behavior. CRUD edge cases, cashier restrictions, printer hardware behavior, and every settings form were not exhaustively tested.
