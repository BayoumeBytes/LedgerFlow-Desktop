---
title: Statement workflow
tags: [ledgerflow, statements, pdf]
---

# Statement workflow

This is the complete path for the account statement tab and its PDF print action.

## Screen flow

```text
StatementsScreen
  → customer picker loads customers
  → user selects customer
  → StatementsViewModel selects customer ID
  → CustomerStatementPresenter loads statement pages
  → screen renders ledger and paging controls
  → user chooses Preview / print statement
  → buildCustomerStatementPdf loads complete print data
  → PdfPreviewDialog displays the document
```

The user sees the customer name and business details. The customer ID is used internally for API requests and is not printed.

## Data loaded for the screen

`StatementRepository.getStatement` requests the selected customer's ledger for `from` and `to`. The server response contains the customer name, period, summary, entries, cutoff, and pagination. The presenter uses the server cutoff when moving between pages so the displayed result is consistent.

## Data loaded for the PDF

| Data | Repository function | Why it is needed |
| --- | --- | --- |
| Statement pages | `getStatement` | Ledger rows, dates, descriptions, debit, credit, and running balance |
| Customer balance | `getCustomerBalance` | Closing balance, outstanding receivables, and unallocated credit |
| Customer profile | `getCustomerProfile` | Customer name, phone, email, address, and city |
| Company profile | `getCompanyProfile` | Company name, logo/contact details, and document header |
| Customer invoices | `getCustomerInvoices` | Invoice original, paid, and unpaid values |
| Customer payments | `getCustomerPayments` | Posted receipts and payment context |

## PDF layout

The PDF is designed as a customer-facing document:

- company identity and contact information at the top;
- statement number, period, and account label;
- `TO CUSTOMER` with the customer's name and contact details;
- invoice or ledger table with original, paid, and unpaid amounts;
- total unpaid and unallocated credit;
- closing balance or balance due with its as-of date;
- notes and remittance information.

Internal IDs are excluded from the printed document. The displayed **paid** value is the amount applied through payment allocations. Unallocated payment credit is shown separately and is not silently treated as an invoice payment.

## Source code

- Screen: [`StatementsScreen.kt`](../../shared/src/features/statements/presentation/StatementsScreen.kt)
- View model: [`StatementsViewModel.kt`](../../shared/src/features/statements/presentation/StatementsViewModel.kt)
- Presenter: [`CustomerStatementPresenter.kt`](../../shared/src/features/statements/presentation/remote/CustomerStatementPresenter.kt)
- Repository: [`StatementRepository.kt`](../../shared/src/features/statements/data/StatementRepository.kt)
- DTOs: [`CustomerStatementDto.kt`](../../shared/src/features/statements/data/dto/CustomerStatementDto.kt)
- PDF builder: [`PrintDocuments.kt`](../../shared/src/features/printing/PrintDocuments.kt)
- Preview: [`PdfPreviewDialog.kt`](../../shared/src/features/printing/PdfPreviewDialog.kt)

Use [[04 - Code guide]] when you need to understand the classes and functions behind this flow.
