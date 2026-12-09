# Persistent authentication and offline synchronization

The frontend uses the existing Ktor client, constructor injection, Compose lifecycle integration,
StateFlow presentation holders, and platform session-store implementations. No NestJS files were
changed and no backend routes were added. Synchronization is HTTP pull only; there is no direct
client connection to PostgreSQL, push, WebSocket, background financial posting, refresh-token flow,
or saved-password login. SQLite is the local store; the API's sync routes remain the boundary for
exchanging changes with the server. SQLite does not replicate or synchronize itself with PostgreSQL.

## Authentication

`features/auth/data/AuthenticationGateway.kt` is the boundary for a future native device-session
implementation. `AuthRepository` currently implements the cookie API:

- `POST /auth/login` sends exactly `identifier` and `password`.
- `GET /auth/session` has no body or query. A successful response refreshes the cached identity.
- `POST /auth/logout` has no body. The UI loses local session access immediately; cookie and cached
  identity are cleared after the logout attempt, including a timeout or offline failure. The UI states
  when server logout could not be confirmed.

Only one authenticated HTTP client is created in `core/network/HttpClientFactory.kt`. Its cookie jar
preserves host-only matching, domain, path, HttpOnly, encoding, Secure, and the absolute expiry.
`session` and `__Host-session` have a maximum fixed lifetime of 24 hours. A later session inspection
cannot slide the existing deadline. A new explicit login clears the previous jar before establishing
its own lifetime. Production `__Host-session` cookies must arrive over HTTPS, be Secure, use `/`, and
have no Domain attribute. Values are opaque; no application code interprets a token payload.

Android uses the existing Android Keystore AES-GCM key and an atomic encrypted file in
`noBackupFilesDir`. iOS cookies and identity use Keychain with
`AfterFirstUnlockThisDeviceOnly`. Darwin's separate NSURLSession cookie storage is disabled so
clearing the shared jar cannot leave a second native session behind. Passwords are never persisted;
authentication bodies and Cookie/Set-Cookie headers never enter the business cache or write journal.

The app validates identity on launch/resume and before each foreground sync cycle. Polling discovers
reconnection and revalidates before catching up. With a valid saved cookie and cached identity, cached
screens are available immediately while validation is attempted. Unavailable networking/server and
401 are different states: an unavailable server allows offline access to the saved identity, whereas
401 clears session access and requires login. A 403 locks access, quarantines the previous cache,
forgets the offline identity, and fetches current identity/permissions before reopening the workspace.
An unavailable permission refresh cannot reopen the quarantined identity. No company means no company
synchronization. VIEWER sessions cannot send business writes; backend permissions remain authoritative.

## Cache isolation and persistence

Every partition, local draft, pending operation, and cursor is keyed by API environment, user ID and
company ID. In-flight HTTP results carry an authorization generation; results from an older session
cannot populate the new session's UI. Presentation holders and navigation reset before a new identity
is shown. Language and theme preferences are device-wide and persist across sign-in. Demo-only
role/expense/report state remains separately scoped so local edits do not carry across accounts.

`core/offline/OfflineDatabase.kt` persists its versioned JSON snapshot as one SQLite value before
publishing its in-memory revision. `multiplatform-settings` stores ordinary app preferences such as
theme and language. The snapshot holds active cache partitions, bootstrap stages, local invoice
drafts, and the operation journal. Use `LocalAppPreferences.settings` for additional non-secret
typed preferences such as window dimensions, last-selected company, and UI choices; never store
tokens or credentials there. Snapshot serialization runs outside the main dispatcher. A failed write
does not advance the in-memory cursor. Unsupported/corrupt storage is reported rather than silently
deleting financial requests whose results may be uncertain. Existing platform cache files and
language/theme preferences are migrated on first access.

The settings library uses Android `SharedPreferences`, iOS `NSUserDefaults`, and JVM Java
Preferences for ordinary values. These settings are not a secure store.

Android stores the bulk cache in SQLite under `noBackupFilesDir`; the serialized snapshot is
encrypted with the existing device-bound Keystore AES-GCM key. iOS stores it in an Application
Support SQLite database protected until first unlock and excluded from backup. Session cookies use
native secure storage: Linux Secret Service over D-Bus (including compatible KWallet
implementations), Windows Credential Manager, and macOS Keychain. Android uses Keystore-backed
AES-GCM encryption; iOS uses Keychain.
The JVM implementation migrates any session value written by the intermediate `PreferencesSettings`
implementation into the native keyring and removes the plaintext copy after a successful migration.
The SQLite database and parent directory have owner-only permissions. Desktop bulk cache is not
encrypted by this implementation. Do not manually delete a cache with ambiguous writes without
reviewing those operations against the server first.

## Pull synchronization

`core/sync/SyncGateway.kt` decodes the supplied v1 contract. Advertised routes must remain on the same
origin and under the configured API prefix. Event cursors and sequence values remain decimal strings;
comparison never narrows them to Long or floating point. Resource pagination cursors remain opaque IDs.

`SyncEngine`:

1. Reads `/sync/status` and checks company ID, schema version, and pull capabilities.
2. Starts bootstrap in a separate stage and saves the original manifest checkpoint.
3. Downloads all advertised customer, product, invoice, payment, credit-note, refund and expense feeds,
   follows advertised detail routes, and saves each completed feed page. The first request omits `after`.
4. Downloads advertised projections and customer balances.
5. Replays from the original checkpoint, not the latest cursor seen after downloading the tables.
6. Activates the stage only after replay is caught up. Failed/interrupted bootstrap leaves the previous
   active cache available. A later attempt starts a fresh stage from a fresh checkpoint.

Normal replay refetches UPSERT and relevant INVALIDATE resources. DELETE stores a tombstone; ARCHIVE
excludes the row from active lists while retaining historical details. Invoice voids refetch the
invoice rather than delete it. `salesReturn.posted` fetches the credit note. Inventory invalidation
refreshes product details and its stock projection. Balance and statement events invalidate cached
projections. Membership events revalidate identity. A changed authorization generation stops the old
replay from restoring a quarantined cache.

Each page is prepared in memory and saved together with its `nextCursor`. A transient detail failure
leaves both records and cursor unchanged. Duplicate sequences are skipped. Replay continues while
`hasMore`; pages that make no progress are rejected. Expired/ahead cursors cause fresh bootstrap.
Schema changes fail safely until the frontend supports them. Polling stops when the app is inactive,
uses exponential backoff with jitter, and honors Retry-After seconds or HTTP dates for 429 responses.

## Offline reads, drafts and online writes

Connected feature repositories automatically use the same cache-aware engine. Previously fetched
queries are available offline; list summaries can also be reconstructed from bootstrapped details.
Archived/deleted rows are excluded, and customer invoice/payment lists plus invoice credit-note
history remain available from downloaded records. A missing report, statement date range, or other
uncached projection produces an unavailable state: the app does not fabricate financial totals.
Unknown cached customer balances display a dash; a fetched balance keeps the server's amount/currency.
Money and quantities remain exact decimal strings.

**Offline workspace** appears in the desktop sidebar and mobile More menu. It contains local invoice
drafts and pending operations. **Save locally** is also available in the existing invoice form. Local
drafts are explicitly labelled `LOCAL DRAFT`, carry no official invoice number, and do not affect
balances or stock. Free-form draft lines support description, unit, quantity and unit price; catalog
lines preserve product IDs. Publication creates a server draft only. Issuance is a separate confirmed
online action. The invoice detail dialog also offers versioned server-draft PATCH and DELETE; the
PATCH DTO intentionally has no notes property.

For every business write, the journal saves the exact serialized request before network dispatch.
Financial POSTs require an idempotency key. Sends are serialized; repeating an already confirmed key
returns its recorded receipt instead of posting again. New uncertain requests stay pending across
process restart. An explicit retry reuses exactly the saved key and body. Creating and issuing an
invoice or credit note use different keys. A 429 retains the operation and persists its retry deadline.
OkHttp automatic connection retries are disabled so unkeyed requests are not silently replayed.

Unkeyed PATCH/DELETE timeouts require a server-state read first. DELETE returning 404 confirms that the
draft is absent. If the current integer version is unchanged, the UI offers **Retry reviewed request**
with the saved body/version. A different version remains blocked for human review; financial changes
are not merged. No write is marked confirmed until its successful HTTP response has been persisted.
Local drafts with uncertain publication cannot be edited into a second accidental publication.

## Where to edit

| Concern | Files under `shared/` |
| --- | --- |
| API URL | `src/core/network/ApiConfig.kt` (`-Dledger.apiBaseUrl=...` override for desktop development) |
| Authentication contract/identity | `src/features/auth/data/`, `data/dto/` |
| Authentication lifecycle and sync scheduling | `src/features/auth/presentation/login/LoginViewModel.kt` |
| Shared client/cookie matching | `src/core/network/HttpClientFactory.kt`, `PersistentCookiesStorage.kt` |
| Platform secure storage and transport | `src@android/`, `src@ios/`, `src@jvm/` session/cache/engine files |
| Scoped cache, atomic persistence, journal | `src/core/offline/` |
| Sync DTOs, routes and replay | `src/core/sync/` |
| Local draft and pending-write UI | `src/features/offline/presentation/` |
| Server invoice draft edits | `src/features/invoices/presentation/edit/ServerInvoiceDraftDialog.kt` |
| Lifecycle hooks and identity isolation | `src/app/App.kt`, `app/navigation/LedgerWorkspace.kt` |
| Scenario tests | `test/offline/` and existing `test/PersistentCookiesStorageTest.kt` |

## Verification status

The latest instruction forbids further builds and test execution. No build or test was started after
that instruction; the previously running validation sessions were stopped.

Before the interruption, shared JVM source and JVM test compilation succeeded for an intermediate
revision. Several existing suites and the new local-draft persistence and ambiguous PATCH guard tests
passed. That run stopped on an offline-read hang; the synthetic response coroutine context has since
been corrected in source and a timeout added to the transport tests. These fixes and later changes
have **not** been executed. Android validation did not produce a completed result. iOS compilation,
Keychain behavior, Android Keystore behavior and mobile lifecycle/reconnect behavior have not been
verified on devices. Linux cannot verify the Apple toolchain.

The authored tests cover cookie expiry/security and restart, offline identity/reconnect, 401/403,
logout, null company, company isolation, bootstrap replay from the original checkpoint, cursor expiry,
duplicate events, interrupted replay, tombstones/archives, authorization changes, ambiguous keyed and
unkeyed writes, duplicate taps, readonly roles, and exact cached financial values. Auth tests use the
version-catalog coroutines test dependency; no production networking library was replaced or upgraded.

When execution is authorized, use `./kotlin test --platform jvm --include-module shared` and the Android
equivalent. Use a Mac with the installed Apple toolchain for iOS tests. Run builds/tests sequentially
or with separate build directories to avoid the incremental snapshot conflict observed earlier.

## Limits

- Foreground polling detects reconnect; there is no background service or public server push API.
- SQLite currently stores the existing versioned JSON snapshot as a value, preserving bootstrap,
  cursor, draft, and journal transaction semantics. It is not yet a normalized set of indexed business
  tables; large deployments need that migration plus cache/journal retention policies.
- Statements/reports that were never fetched for the requested range remain unavailable offline.
- Existing demo-only expense/report/settings views are not converted to new server CRUD by this change;
  downloaded expenses are retained in the scoped sync cache. Demo data is not represented as synced data.
- Native storage and lifecycle paths require real Android/iOS verification before release.
