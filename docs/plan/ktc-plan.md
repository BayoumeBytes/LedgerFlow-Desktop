# KMP Client: Product Variants (Colors) Support

Status: planned (revised 2026-12-18). Companion to `docs/plan/product-variants.md`, which describes server Phases 1–6.

## Goal

Make the Kotlin Multiplatform client (`/home/byomi/projects/ktc-kmp`) variant-aware end to end: invoices, inventory, the color library, per-product variants, and member permission management.

## Decisions (confirmed with user)

- **Scope:** full support. This covers variant-aware invoices and inventory, the color library, variant management UI, and the member `COLOR_CREATE` permission screen.
- **Invoice color UX:** inline `colorCode` only on invoice lines, with no separate variant picker. The server quick-creates the color and variant when allowed, and returns its 403 message otherwise.
- **`hasVariants` detection:** the server product response gains `hasVariants`. The client does not infer it.

## Current state (verified 2026-12-18)

**Server (`/home/byomi/projects/Invoice_Maker_and_INV_Management/server`)**

- Phases 1–6 are committed (latest `9d3e322`; the draft's earlier commits were not re-checked).
- `src/modules/product/product.service.ts` already has `hasVariants: product.hasVariants ?? false` in `productData()` (line 394). This is **uncommitted**, and the same diff contains an unrelated line-wrap change near line 186.
- `docs/openapi.json` has **no** `hasVariants` entry (0 matches). Neither does the client's `openapi.json`.
- Untracked `plans/` and `docs/plans/` directories exist alongside this file.

**Client (`/home/byomi/projects/ktc-kmp`, branch `development`, last commit `fca8e92`)**

- The client `openapi.json` already contains the new paths (`/colors`, `/colors/bulk`, `/colors/import`, `/products/{id}/variants*`, `/company/members*`) and the `Color`, `ProductVariant`, and `CompanyMember` schemas. No Kotlin code uses them yet.
- **The working tree already has uncommitted edits** in files this plan touches: `Localization.kt`, `LedgerWorkspace.kt`, `StockAdjustmentPresenter/Route/State.kt`, `InventoryScreen.kt`, `ServerProductDetailDialog.kt`, `StockAttentionSection.kt`, and the `values/` and `values-ar/` `strings.xml` files. Someone (possibly a previous session) has started inventory work. **Those changes must be reviewed before Step 3 starts**, so the plan does not overwrite or duplicate them.
- `HttpClientFactory` sets `ignoreUnknownKeys = true`. New response fields are silently dropped, so the app runs but cannot see colors or variants.
- Architecture: Compose Multiplatform in `shared/src` (`app`, `core`, `features`); Ktor `HttpClient` with a cookie jar; `@Serializable` DTOs; repository → presenter/ViewModel → Compose screen; money kept as exact decimal strings; idempotency keys on writes; no local database.
- Server quantities are `numeric(22,6)`, so they can have up to 6 decimals. The client DTOs currently use `Long`.

## Preconditions (do before Step 1)

1. **Server:** commit the `hasVariants` change on its own, without the unrelated line-wrap, and add `hasVariants` to `docs/openapi.json`. Then copy the updated schema to the client's `openapi.json`. Confirm the server response with a real call against a variant product.
2. **Client:** decide what to do with the existing uncommitted edits. Options: (a) commit them as a WIP branch, (b) stash them, or (c) keep them and build on them. Read them first. Do not discard them.
3. Create a feature branch in `ktc-kmp` for this work (for example `feature/product-variants`). Do not commit to `development` directly.

## Step 1: data layer (shared module)

**Money and quantities (do first, everything else depends on it)**

- Introduce one `DecimalNumber` type. It stores the exact decimal string and serializes to and from a raw JSON number through a custom `KSerializer`. Use it for `quantity`, `quantityChange`, `expectedQuantity`, `openingQuantity`, and `lowStockThreshold`.
- Replace the `Long` quantity fields in existing DTOs. Update `StockAdjustmentState.validationError` and its tests to match.
- Test: round-trip `10.5`, `0.000001`, and `-3` without precision loss.

**Products**

- `features/products/data/dto/ProductListItemDto.kt`: add `hasVariants: Boolean = false` with a trailing default, so existing positional test constructors still compile.
- `ProductCatalogRequest` stays unchanged. The server allowlists PATCH fields.

**Colors** (new `features/colors/data/`)

- `dto/ColorDtos.kt`: `ColorDto(id, code, codeKey?, name, hex?, isActive, createdAt, updatedAt)`, `CreateColorRequest(code, name, hex?)`, `UpdateColorRequest`, `ColorPageDto`, `ColorCreateResult(created, color)`, and bulk/import request and result types (`created`, `existing`, `duplicatesInFile`, `results`).
- `ColorRepository.kt`: `GET /colors` (`q`, `page`, `pageSize`, `includeArchived`), `POST /colors`, `GET` and `PATCH /colors/{id}`, `POST /colors/{id}/archive`, `POST /colors/bulk`, `POST /colors/import`.
- `POST /colors` returns **200 for an existing color and 201 for a new one**. Show "Using existing color X – Name" when `created=false`.

**Variants** (new `features/products/data/dto/ProductVariantDtos.kt`)

- New `ProductVariantRepository`. Keep it separate from `ProductRepository`.
- Types: `VariantColorDto(id, code, name, hex?, isActive?)`, `ProductVariantDto(id, productId, color, sku?, unitPrice: String, costPrice?, lowStockThreshold?, quantity: DecimalNumber, isActive, createdAt?, updatedAt?)`, `VariantPageDto`, a bulk row (`colorId?` or `colorCode?`, `colorName?`, `unitPrice?`, `costPrice?`, `openingQuantity?`), and a bulk result (`created`, `duplicates`, `duplicatesInRequest`, `variants`).
- Endpoints: `GET` and `POST /products/{id}/variants`, `POST /products/{id}/variants/bulk`, and `POST .../archive` and `.../unarchive` (both return 204).

**Inventory** (`features/inventory/data/dto/InventoryDtos.kt`)

- `InventoryBalanceDto`: add `variant: InventoryVariantDto?`, `variants: List<InventoryBalanceDto>?`, `companyId?`. For variant products, `/products/{id}` returns a grouped object with a total and nested variant rows.
- `InventoryMovementDto`: add `variantId?`.
- `AdjustInventoryRequest`: add `variantId: String?`.

**Invoices** (`features/invoices/data/dto/`)

- `CreateInvoiceItem`: add `variantId?`, `colorCode?`, `colorName?`, `hex?`. `variantId` and `colorCode` are mutually exclusive. `colorName` and `hex` are only allowed with `colorCode`. `UpdateInvoiceDraftRequest` reuses this type.
- `InvoiceDetailLineDto`: add `variantId?`, `colorCode?`, `colorName?`.

**Members** (new `features/company/data/`)

- `CompanyMemberDto`, `MemberPageDto`, `UpdatePermissionsRequest(permissions)`, and `CompanyMembersRepository` for `GET /company/members` and `PUT /company/members/{userId}/permissions`.

## Step 2: invoice flow (inline color code only)

- `CreateInvoiceState.kt` / `CreateInvoicePresenter.kt`:
  - `ServerInvoiceLine` gains `hasVariants`, `colorCode`, optional `colorName` and `hex`, and `variantId?`. Only lines loaded from an existing draft carry `variantId`.
  - `addProduct` marks variant lines and requires a color code.
  - `validationError` rejects a variant line with a blank color code.
  - `toRequest()` sends either `variantId` (preserved draft lines) or `colorCode` with optional name and hex, never both. For variant lines it **omits `unitPrice`**, so the server applies `variant.unit_price`.
  - The totals preview may show the product price as a labelled estimate.
- `ServerInvoiceDraftForm.kt`: keep `variantId`, `colorCode`, and `colorName` on loaded lines rather than overwriting them. Add a color-code field, with optional name and hex, for variant lines. Validate before PATCH, because the server rejects `colorName` or `hex` without `colorCode`.
- Errors flow through `ApiProblemDto.detail` → `ErrorText`. Show the server's 403 text (for example "Color X does not exist; ask an admin to add it") and the "Using existing color…" message verbatim. Keep the existing idempotency-key retry behavior.
- `InvoiceDetailMapping.kt`, `InvoiceDocument.kt`, `ServerInvoiceDetailDialog.kt`, and `PrintDocuments.kt`: append `colorCode` and `colorName` to the line description so issued invoices show the snapshot. `CreditNoteEditor` needs no request change.

## Step 3: inventory flow

**Start by reviewing the existing uncommitted inventory edits (see Preconditions).**

- `StockAdjustmentPresenter`, `State`, and `Route`: after a product is selected, use the grouped balance response. For `hasVariants` products, show a variant selector built from `balance.variants` (archived variants filtered out). Display **that variant's** quantity, send `variantId`, and validate against the selected row. Non-variant behavior stays exactly as it is today.
- `InventoryScreen`, `InventoryViewModel`, and `InventoryListState`: show a color column and per-variant rows in flat mode, or nested variant rows in grouped mode.
- `ProductDetailPresenter` and `ServerProductDetailDialog`: add a per-variant stock table with a color swatch and code, and movement rows labelled by variant. Opening "Adjust stock" from a variant row preselects that variant.
- `StockAttentionSection`: mark which color is low. The product-level `isLowStock` now means "any variant is low".

## Step 4: color library UI (new)

- `features/colors/presentation/`: `ColorsViewModel`, `ColorsListState`, `ColorsScreen` (server `q` search, pagination, include-archived toggle), `ColorEditorDialog` (code, name, hex), an archive action, and a bulk/import dialog that accepts JSON rows or pasted CSV.
- Show `duplicatesInFile` and get-or-create results.
- Visibility: OWNER and ADMIN get create, edit, and archive. MEMBER gets create and relies on the server 403 when `COLOR_CREATE` is not granted, because the session carries only the role, not permissions.

## Step 5: variant management UI (new)

- On the product detail dialog, add a "Variants" tab backed by `ProductVariantRepository`.
- List variants with color swatch and code, price, stock, and active state.
- Add variants through a bulk form: pick a library color or type a `colorCode`, with optional prices and `openingQuantity`.
- Report duplicates from the server response, and offer archive and unarchive actions.
- Surface the 409 for products that have uncolored stock and for archived colors.

## Step 6: member permissions UI (new)

- `features/company/presentation/`: `MembersViewModel` and `MembersScreen`. Place it under Settings (see Open questions).
- Paginated list with role and permission chips, and a `COLOR_CREATE` toggle wired to the PUT endpoint.
- OWNER and ADMIN only. The VIEWER toggle is disabled.
- Add entries to `Destinations.kt` (`Pages`). Wire the ViewModels in `App.kt` and `LedgerWorkspace.kt` using the existing `ApiClient.httpClient` and `ApiConfig.BASE_URL` pattern.

## Step 7: tests and docs

- Update existing tests in `shared/test/` for the new DTO fields and decimal quantities: `CreateInvoiceRequestTest`, `InventoryPresentationTest`, `ProductCatalogPresentationTest`, `InvoiceDetailDtoTest`, `CorrectionPresentationTest`, and `InvoiceTotalsPreviewTest`.
- New tests:
  - `variantId` and `colorCode` exclusivity in requests
  - variant line validation
  - variant-aware adjustment state
  - decoding of variant-bearing inventory and invoice fixtures
  - role gating in the color and member screens
  - `DecimalNumber` round-trips
- Update `docs/FRONTEND_STRUCTURE.md` feature table.
- Add new user-facing strings to `Localization.kt` and the Compose resources, following the existing `L("…")` pattern, in both `values/` and `values-ar/`.

## Verification

- Client: run the shared module's test task (confirm the exact Gradle task name in `shared/build.gradle.kts`). Run the desktop app against a dev server and walk through: create a variant invoice line, adjust variant stock, add a color from the library, and toggle `COLOR_CREATE` as an admin.
- Server: call `GET /products` and `GET /products/{id}` for a variant product and confirm `hasVariants` is present.
- Per step: each step ends with its tests passing before the next step starts.

## Acceptance criteria

- A variant product shows its variants in the product detail and in inventory.
- An invoice line with a color code saves, prints, and displays the color snapshot.
- A MEMBER without `COLOR_CREATE` sees the server's 403 message, shown verbatim.
- Quantities with 6 decimals survive a round-trip without changing value.
- Existing non-variant invoice and inventory behavior is unchanged, covered by the existing tests.

## Risks

- **Pre-existing uncommitted client edits** in the files this plan touches may conflict with the plan. Mitigation: review them first (Preconditions).
- **`DecimalNumber` touches many DTOs.** Doing it first, in one commit, keeps the change contained.
- **Server-side behavior** (`unitPrice` omission, quick-create rules) is assumed from the server docs. Verify against a running server before relying on it in Step 2.

## Suggested order

Preconditions → Step 0 → Step 1 (including `DecimalNumber`) → Steps 4 and 5 (so colors and variants exist to manage) → Step 6 → Step 2 → Step 3 → Step 7.

Invoice and inventory changes are what users hit first, but the management screens make the data reachable, so they come earlier.

## Open questions

1. **Permissions screen placement:** Settings, or a sidebar page? The plan assumes Settings.
2. **Uncommitted client edits:** keep, stash, or commit as WIP? (See Preconditions.)
