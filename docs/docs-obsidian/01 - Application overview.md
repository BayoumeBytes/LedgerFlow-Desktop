---
title: Application overview
tags: [ledgerflow, application]
---

# Application overview

## What the application is

LedgerFlow helps a company manage customers, invoices, receipts, customer balances, credit notes, refunds, products, stock, expenses, reports, and printable statements.

The Android, iOS, and desktop applications share the main Compose Multiplatform code. The server owns business records, authorization, financial calculations, posting, and company membership.

## User journey

```text
Open application
  → restore and validate session
  → sign in or register
  → verify email when required
  → create or select active company
  → open company workspace
  → use feature page
  → refresh related data after a successful write
```

`App` creates the repositories and view models. It decides whether to show authentication, registration, company setup, or the signed-in workspace. `LedgerWorkspace` owns page navigation, sidebar behavior, dialogs, and refresh coordination.

Source: [`App.kt`](../../shared/src/app/App.kt) and [`LedgerWorkspace.kt`](../../shared/src/app/navigation/LedgerWorkspace.kt).

## Main areas

| Area | Purpose | Typical user action |
| --- | --- | --- |
| Dashboard | Operational overview | Review sales, collections, balances, and stock attention |
| Customers | Customer records and account context | Select a customer, inspect details, balance, invoices, or payments |
| Invoices | Sales documents | Create draft, edit, issue, void, or inspect an invoice |
| Payments | Money received | Record receipt, allocate credit, reverse or inspect a payment |
| Credit notes | Corrections to issued invoices | Credit original invoice lines and optionally restock returns |
| Refunds | Money returned to a customer | Record a refund from available payment credit |
| Products | Catalog | Create, edit, archive, and configure stock tracking |
| Inventory | Physical stock | Review quantity, movement history, adjustment, or reversal |
| Expenses | Company spending | Record and filter expenses |
| Statements | Customer ledger | Select a customer, view the account statement, preview or print PDF |
| Reports | Company reporting | Review period reports and receivables aging |
| Settings | Account and company administration | Edit profile, company, financial settings, logo, language, and theme |

## Shared behavior

- Business data is loaded from the authenticated API.
- Screens expose loading, success, empty, and error states.
- Financial writes use server rules, current versions, and idempotency keys where required.
- After a write, related pages refresh so balances and summaries do not remain stale.
- User IDs, company IDs, and customer IDs are internal identifiers and are not customer-facing document labels.

Read [[02 - Functionalities]] for business rules and [[04 - Code guide]] to follow the implementation.
