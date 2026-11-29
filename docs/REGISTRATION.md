# Registration and mandatory company setup

The login page links to a two-step form. Step one collects every required register field (first name,
last name, email, username, password and phone number), plus a local password confirmation. Next only
validates and changes screens. Step two requires a company name and offers the optional company
email, phone, address, logo URL, additional details and invoice footer. English and Arabic labels use
the existing resource lookup and RTL layout.

Final submission uses the existing cookie client in this order:

1. `POST /api/v1/auth/register` with exactly the documented account fields.
2. `POST /api/v1/auth/login` with identifier and password, since register returns a user profile and
   does not promise a session cookie.
3. Validate `GET /api/v1/auth/session`, then `POST /api/v1/companies` with the company fields.
4. Read `GET /api/v1/auth/session` again and confirm active membership in the returned company.

The normal authentication coordinator revalidates the cookie session before opening the workspace
and starting company synchronization. Existing signed-in accounts without an active company must
complete the same company form. There is no skip action. Signing out remains available.

The backend has no combined account/company transaction, account deletion route, company activation
route or company-create idempotency contract. A failed setup can leave an account registered. The UI
asks the user to sign in and finish setup rather than repeat registration after an uncertain result.
A protected marker scoped by API environment and user is written before company creation. A timeout,
interrupted response or process restart preserves it; status checks only read membership and never
repeat an uncertain company POST. If the server never establishes active membership, setup stays
blocked pending server reconciliation. Definite validation/auth/rate-limit rejections allow correction
and another submission. No Idempotency-Key is invented for registration or company creation.

Account/password fields remain in memory; passwords are cleared after sign-in, failure or leaving the
flow. They are not placed in saveable UI state, the offline operation journal or setup markers.
Request/state string representations redact account fields. Company setup uses a local-only request
attribute allowing only the exact companies POST through the shared engine before a company cache
scope exists. All requests still use the existing authenticated client and server authorization.

`shared/test/RegistrationTest.kt` contains contract, validation, duplicate-submit, partial setup,
process-restart, membership confirmation, request-isolation and account-isolation cases. These tests
were authored but not executed: the user requested no builds or test runs. Source syntax and resource
XML were inspected separately; Android/iOS UI and server integration remain unverified.
