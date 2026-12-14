# SinCloud comparison

Assessment date: 2026-12-15  
Target: [demo.sincloud.app](https://demo.sincloud.app/)  
Entry path: **Try as the owner**

The public product page was also reviewed: [sincloud.app/pos](https://sincloud.app/pos/). Items in the section marked “public-page claim” below come from SinCloud’s product description and were not all independently exercised in the demo.

## Executive summary

SinCloud is a café-oriented point-of-sale system with an owner back office. For this project, the reusable reference is the general business flow: select a register, build a bill from catalogue items, save or complete it, accept payment, and track open/closed/voided sales. Café-specific workflows are intentionally excluded below. The reusable areas are catalogue, stock, cash-control, contacts, accounting, staff, printers, settings, language, and theme.

The current application is stronger in accounting-style business records: invoices, invoice payments, customer balances/statements, expenses, products, inventory adjustments, reports, corrections, PDF printing, authentication, and company settings. It does not currently expose a comparable POS/till workflow, cash-box/safe controls, or the SinCloud operational back-office sections.

## What was observed in SinCloud

### Entry and roles

- Demo landing page with English/Arabic language selection and light/dark theme selection.
- Separate **Try as the owner** and **Try as a cashier** entry points.
- Owner session identified as `Demo Owner · Administrator`.
- Demo data is explicitly reset at 12:00 AM.
- Owner session has a back-office return action, a register selector (`BOX-000001`), language, theme, and sign-out controls.

### Point of sale

- Counter ordering and register selection.
- Product grid with category filters, four pages of products, and item prices.
- Categories observed: Shisha, Coal, Hot Drinks, Tea, Soft Drinks, Water, Juices, Chocolates, Desserts, Ice Cream, Snacks, Sandwiches, and Cigarettes.
- Bill summary with subtotal, tax, total, and USD conversion.
- Save an open bill or complete a bill; the demo showed unpaid open bills and closed cash/card sales.

### Sales and cash operations

- Sales register with date range and tabs for All, Open, Closed, and Voided receipts.
- Sales totals include orders, takings, tax collected, gross profit, and cost.
- Receipt detail/actions are available from the sales list.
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

- Item pictures and selling by weight or a specified amount.
- Lebanese pounds and dollars shown on every bill, with shift readings in both currencies.
- Payment by cash, card, or customer account/tab, plus returns and refunds.
- 58 mm and 80 mm receipt-printer support.
- Recipe-based stock depletion, bundles/offers, low-stock warnings, supplier-delivery costing, counts, waste, and expiry tracking.
- Cash-box-per-shift controls with automatic shortage detection, owner withdrawals, and X/Z shift readings.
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
| POS counter ordering            | Counter starts an order and builds a bill                                               | No POS/counter screen or order cart found                                                          | Missing                       |
| Product/category selling grid   | Fast category-filtered product cards with paging                                        | Products and categories exist, but no POS selling grid                                             | Partial                       |
| Save open bill                  | Save an order without completing payment                                                | Invoice drafts exist, but no POS open-bill flow                                                    | Partial                       |
| Complete sale/payment           | Complete bill with cash/card-style payments                                             | Payments can be recorded against invoices                                                          | Partial                       |
| Sales register                  | Date-filtered receipt list and open/closed/voided states                                | Invoice list and reports exist, but not receipt/till state tracking                                | Partial                       |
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
| Item images and weighted sales  | Item pictures and weight/amount sales (public-page claims)                              | No POS item picker or weighted-sale workflow found                                                  | Missing                       |
| Dual-currency operations        | L.L. and USD on bills and shift readings (public-page claim)                            | Multi-currency accounting values exist, but no POS bill/shift display found                        | Partial                       |
| Customer tabs and refunds       | Cash/card/customer account, returns/refunds (public-page claims)                        | Invoice payments and corrections exist, but no POS tab/refund flow found                           | Partial                       |
| Recipes and bundles             | Recipe stock depletion and bundled offers (public-page claims)                          | Product and stock features exist, but no recipe/bundle model found                                 | Missing                       |
| Stock operations                | Low-stock warnings, counts, waste, expiry (public-page claims)                          | Inventory and adjustments exist; these specific workflows were not found                           | Partial                       |
| Shift controls                  | Automatic cash shortage detection and X/Z readings (public-page claims)                 | No shift close/reconciliation workflow found                                                       | Missing                       |
| Accounting depth                | Double-entry, P&L, balance sheet, VAT, margins, accountant export (public-page claims)  | Reports/statements exist; no chart/journal/P&L/VAT/export coverage found as a unified POS workflow | Partial                       |
| Offline/multi-till deployment   | Offline selling, local server, multiple tills, optional cloud copy (public-page claims) | No offline queue, local-server, multi-till, or cloud-sync behavior found                           | Missing                       |

## Features not implemented or not evidenced in the current application

These are the clearest gaps relative to the owner experience observed:

1. **POS/till workflow**: register selection, product selling grid, cart, bill saving, completion, and receipt lifecycle.
2. **Cash control**: cash boxes/registers, safe, cash movements, opening/closing balances, and reconciliation.
3. **Supplier management and delivery receiving**: the current app has products and inventory adjustments but no supplier screen or delivery workflow identified.
4. **Chart of accounts and journal entries**: the current app has reports/statements but no corresponding navigation/screens in the inspected feature tree.
5. **People/staff administration**: user authentication exists, but a people-management UI and cashier permissions workflow were not found.
6. **Printer administration**: invoice/statement PDFs are generated, but printer setup/routing is not represented as a feature.
7. **Receipt-specific statuses and actions**: open, closed, and voided receipt states are not represented by the current invoice navigation.
8. **Advanced product selling**: item images, weighted/amount sales, recipes, bundles, and offers are not evidenced.
9. **Lebanon-specific POS currency flow**: showing L.L. and USD together on bills and shift readings is not implemented as a POS feature.
10. **Tabs and POS refunds**: customer-account tabs, returns, and POS-specific refunds are not evidenced, even though invoice payments and correction features exist.
11. **Stock controls beyond adjustments**: recipe depletion, low-stock alerts, counts, waste, expiry, and delivery-based real-cost calculation are not fully evidenced.
12. **Shift and deployment features**: X/Z readings, automatic shortage detection, offline selling, local-server operation, multiple tills, and optional cloud copy are not evidenced.

## Prioritized implementation recommendation

If the goal is to close the most important SinCloud gap, implement the operational POS slice first:

1. Register/session model and role permissions.
2. Register model with open orders.
3. Fast product/category picker and cart.
4. Save/open/complete bill states and payment methods.
5. Receipt history with void actions and sales totals.
6. Cash-box and safe movements/reconciliation.

The existing product, inventory, customer, payment, reporting, and printing repositories are useful foundations, but POS orders should be modeled separately from invoices until posting/completion rules are explicit.

## Scope and limitations

This is an observed-feature comparison, not a source-code audit of SinCloud. The demo was exercised in a fresh headless Chromium session through **Try as the owner**, then through Back office, the sales register, and a new Counter order. The public POS page was separately inspected for advertised capabilities. Public-page claims such as offline mode, printer widths, recipes, and X/Z readings should be validated in a real deployment before being treated as confirmed runtime behavior. CRUD edge cases, cashier restrictions, printer hardware behavior, and every settings form were not exhaustively tested.
