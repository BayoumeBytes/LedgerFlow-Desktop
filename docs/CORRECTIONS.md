# Invoice issuing, credit notes, returns and refunds

The existing invoice and payment dialogs keep their document layout and shared Material components.
Credit notes and refunds appear in the desktop sidebar and mobile **More** menu. They are hidden
in the local salesperson navigation, like other management screens. The server enforces actual permissions.

## Using the flows

- Open a **DRAFT** invoice, select **Issue invoice**, then confirm. The request sends its current
  version to `POST /invoices/:id/issue`. Lists, dashboard figures, customer balances, stock and the
  open statement refresh after a successful issue.
- From an **ISSUED** invoice, select **Create credit note**, or open **Credit notes** and select an
  issued invoice by number. The picker loads 25 records per page and supports loading more.
- Enter a reason and quantities against the original invoice lines, then **Save draft**. Blank or
  zero quantities exclude a line. Prices and tax amounts cannot be changed in this correction flow.
  The original invoice item ID is required; a product ID cannot substitute for it.
- Open the credit note to **Edit**, **Delete draft**, or **Issue credit note**, with confirmation
  for deletion and issuance. Draft updates, deletes and issue requests carry the displayed version. Product-return drafts saved previously
  with restocking disabled must be edited and saved before they can be issued.
  Stale versions require reloading the note. Issued notes are read only.
- For a sellable **Product return**, restocking is automatic when the note is issued (`restock: true`).
  The server checks the original stock deduction, remaining quantities, stock eligibility and settlements.
  **Issued stock returns only** sends `hasReturn=true`; returns use credit notes, not a separate ledger.
- Open **Refunds → Record refund**, select a customer and a receipt with available credit. Receipts
  load in pages of 25. The same form opens directly from an eligible payment detail dialog.
  Enter the amount, recording method, reference and reason. Currency is fixed to the original receipt.
  This records money already returned; it never sends money or contacts a bank.

Credit-note and refund lists support date filters, pagination and local reference search on the current
page. Clearing dates lists all dates. Credit-note status filters send the original API status values.
Missing server values display a dash; draft credit totals stay unavailable until the server issues them.
Amounts stay decimal strings at the API boundary. USD and LBP are never combined. LBP displays as
whole pounds, including when the API supplies a zero fractional suffix.

## Files to edit

| Change | Location under `shared/src/` |
| --- | --- |
| Invoice issue state and request sequencing | `features/invoices/presentation/detail/InvoiceDetailPresenter.kt`, `InvoiceDetailState.kt` |
| Invoice issue HTTP request | `features/invoices/data/InvoiceRepository.kt` |
| Correction endpoints and response decoding | `features/corrections/data/CorrectionRepository.kt` |
| Credit-note list/detail response fields | `features/corrections/data/dto/CorrectionDto.kt` |
| Credit-note/refund request fields | `features/corrections/data/dto/CorrectionRequests.kt` |
| Correction list filters/pagination | `features/corrections/presentation/list/` |
| Credit-note editor/detail UI and state | `features/corrections/presentation/creditnote/` |
| Refund editor/detail UI and state | `features/corrections/presentation/refund/` |
| Exact input validation | `features/corrections/presentation/components/CorrectionValidation.kt`, `presentation/refund/RefundEditorState.kt` |
| Navigation and refresh callbacks | `app/navigation/Destinations.kt`, `LedgerWorkspace.kt` |
| Shared session client/base URL | Existing `core/network/HttpClientFactory.kt`, `ApiConfig.kt` |
| English/Arabic labels | `app/Localization.kt` and `shared/composeResources/values*/strings.xml` |

The controller and adjacent correction-service sources supplied the request/response contracts.
No new dependencies, backend code, synchronization engine, persistence, PDF, print, export or sharing
features were added.

## Submission safety and verification

Financial POSTs use `Idempotency-Key`. A logical submission retains its key and values after an
uncertain network/server result. Double taps are blocked synchronously before launching the request.
New credit-note and refund forms prevent dismissal while an uncertain submission needs retry, so
closing and reopening cannot silently replace that pending key. Known HTTP rejections unlock editable
forms; stale draft versions require reloading. The server remains authoritative for all financial and
stock eligibility and totals. Pending keys are in memory, not durable across application restarts.

Focused tests are in `shared/test/CorrectionPresentationTest.kt`. No app, Kotlin build, compilation,
network requests or tests were executed for this change, per the user's instruction. Static Kotlin
syntax and resource checks do not substitute for compilation, automated tests or visual verification.

## Return quantities and movement traceability

The product-return form asks for **Quantity returned**, with a preview such as `5 − 2 = 3`.
The request sends `quantity: "2"`; the server adds two eligible returned units to stock on issuance.
This preview is relative to the original quantity and this note only; earlier issued credits are
validated by the backend. Draft creation alone does not move stock. Whole units are required for
physical returns. Other reasons remain financial corrections under the current API contract; when
goods come back after cancellation or duplication, select Product return and explain the cause
in the required reason text.

Backend work still required to display that reason and credit-note ID in movement history:
`CreditNoteService.returnStock` currently stores reason `RETURNED` with the fixed notes text
`Verified sellable credit note return`. The movement is already linked through
`sales_return_item.note_item_id → credit_note_item.note_id → credit_note.id`.
The backend should preserve that link and expose the credit-note ID/number and entered credit-note
reason in its inventory movement response (and may persist those values on the movement if desired).
The frontend already sends the reason on credit-note creation/update. No manual inventory adjustment
is sent after issuance, because that would add the returned quantity a second time.
No backend code was modified.
