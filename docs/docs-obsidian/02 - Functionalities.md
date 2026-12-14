---
title: Functionalities
tags: [ledgerflow, business]
---

# Functionalities

This page describes the product in business language. The API remains authoritative for permission checks, balances, totals, and eligibility.

## Accounts and companies

An account represents a person who can sign in. A company is a separate business context. A membership connects a user to a company and gives the user a role. A signed-in user without an active membership cannot use company-scoped pages.

Registration creates the account. Email verification confirms the address. Company setup creates the company and owner membership. If a company request has an uncertain network result, the client checks membership before trying to create another company.

## Customers

Customers are the common relationship between invoices, payments, balances, and statements. A customer profile contains business contact information. Historical document snapshots remain separate from later profile edits.

## Invoices

The lifecycle is:

```text
DRAFT → ISSUED → settled, credited, or voided when eligible
```

Draft edits use the current invoice version. Issuing assigns the official invoice number and posts the financial document. Payments reduce the amount due. Credit notes reduce the net invoice value. Voiding is only allowed when the server confirms that settlements, credit notes, stock, and version conditions permit it.

## Payments and credit

A payment means money actually received. It may be allocated to one or more eligible invoices or remain as unallocated customer credit. Allocation consumes available credit and reduces the invoice balance. Reversing an allocation restores available credit. A refund records money already returned; it does not initiate a bank transfer.

## Credit notes and returns

A credit note is created against original invoice lines. It can correct quantity, price, discount, cancellation, duplication, or another supported reason. A product-return note may restock eligible sellable units when issued. Saving a draft does not move stock.

## Products and inventory

Products hold catalog data and a stock policy. Inventory records current quantities and an auditable movement history. Adjustments require a reason and can use an expected quantity to detect concurrent changes. Eligible movements can be reversed rather than deleted.

## Statements and reports

A customer statement combines the server ledger with customer, invoice, payment, and balance data. It shows activity for a date range and can produce a PDF. Reports summarize company activity, receivables, overdue amounts, and inventory valuation according to the API's reporting policy.

## Data rules

- Money is exchanged as decimal strings in major units.
- Every monetary amount has a currency; USD and LBP are not added together without an explicit exchange-rate operation.
- Server-calculated balances and totals are displayed by the client; the client does not replace the ledger with local calculations.
- Financial and inventory mutations are online operations. The app does not queue them for offline posting.

The detailed statement sequence is in [[03 - Statement workflow]]. The implementation map is in [[04 - Code guide]].
