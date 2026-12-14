# Verified mobile authentication — AP-0056

The optional mobile exchange retains Clerk Google sign-in and issues the existing canonical application JWT. Email OTP and protected administrator flows remain unchanged. The feature is disabled by default; it does not configure a real Clerk tenant or modify the mobile client. AP-0057 delivers [profile onboarding](mobile-profile-onboarding.md); AP-0058 delivers store onboarding; AP-0081/AP-0082 connect the actual mobile screens.

## Enable and request flow

Set these through the approved secret/configuration mechanism, never a committed credential file:

- `MOBILE_AUTH_ENABLED=true`.
- `MOBILE_CLERK_ISSUER`: the exact HTTPS issuer **origin**, with no trailing slash, query, credentials or path.
- `MOBILE_CLERK_AUDIENCE`: dedicated audience, default `auto-parto`; `convex` is rejected.
- `MOBILE_CLERK_SECRET_KEY`: backend-only Clerk secret with session read access. Never include it in Expo public environment variables.

Customize the Clerk **session token** to contain the dedicated `aud` claim. Obtain that session-bound credential through the client session-token flow; it must contain authentic `sid`, `sub`, `iss`, `iat`, `exp` and RS256/kid. Do not use a named custom JWT template: Clerk documents that custom template tokens are not session-bound and cannot supply `sid`. Existing Convex tokens are not suitable. No tenant/dashboard change was made by this task. Sources: [Clerk session tokens](https://clerk.com/docs/guides/sessions/session-tokens), [session-token customization](https://clerk.com/docs/guides/sessions/customize-session-tokens), [JWT template limitations](https://clerk.com/docs/guides/sessions/jwt-templates).

1. `POST /auth/mobile/exchange`, header `Authorization: Bearer <session-bound provider JWT>`. No caller identity/role/email body is accepted as authority. The existing authentication limiter applies; this exchange uses the peer address and does not trust a caller-supplied X-Forwarded-For identity.
2. Server obtains JWKS only from the configured issuer's `/.well-known/jwks.json`, validates RS256/signature/kid, exact issuer, dedicated audience, expiry, issued-at and not-before. Impersonation/pending credentials are rejected. Editable metadata is ignored.
3. Server checks `GET https://api.clerk.com/v1/sessions/{sid}` with its backend secret and requires an active unexpired session, matching user and no impersonation actor. Non-404 provider errors, malformed/unavailable data and timeouts fail closed. See [Clerk Backend API](https://clerk.com/docs/reference/backend-api) and [Backend session object](https://clerk.com/docs/reference/backend/types/backend-session).
4. PostgreSQL maps SHA-256 of configured issuer plus verified subject to `provider='clerk-mobile'` and a canonical UUID. Email is never used for linking. First login creates UNASSIGNED; concurrent requests use a transaction-scoped advisory lock and the existing unique provider/subject index. The existing creation-audit trigger is retained. No welcome credit or wallet is created.
5. Response is `{accessToken, expiresAt, profile}`. Canonical expiry is the earlier of provider credential expiry and configured session TTL, capped at five minutes. The JWT uses the existing signer/keys, canonical UUID/role, a mobile session marker and a protected session reference. It carries a synthetic `<UUID>@mobile.invalid` internal principal email, never a verified contact email. The bootstrap response omits email; legacy email-based account linking remains unavailable.
6. `GET /api/v1/mobile/me` with the canonical token returns server-owned UUID, role, onboarding/suspension state and version. AP-0057 persists profile fields and language; initial values are empty/`en` until saved. These are server-owned values, not provider metadata. Provider tokens cannot call protected APIs directly.

## Authorization, revocation and isolation

Every protected mobile-token request reloads the mapped account and validates the current provider session. There is **no positive session-status cache**: provider revocation, deletion, inactive sessions and subject mismatch produce 401; provider/database failure produces safe 503. A changed persisted role requires a fresh exchange. Only UNASSIGNED/BUYER/SELLER may use this mobile flow; mobile provider identities cannot become ADMIN at either the application or database boundary.

UNASSIGNED or incomplete accounts may access only GET `/api/v1/mobile/me`, PATCH `/api/v1/mobile/me/profile`, PATCH `/api/v1/mobile/me/language` and PUT `/api/v1/mobile/me/store`; AP-0057 implements profile/language writes with role/ownership checks; store writes remain AP-0058. They cannot access generic authenticated-only legacy routes. A non-ACTIVE account can read its own bootstrap state but cannot mutate even onboarding. A suspended account receives a restricted token for that display, not marketplace access. Disabling the feature rejects previously issued mobile tokens while preserving ordinary OTP tokens. Public health/docs/auth routes retain their existing public behavior.

Account linking to an existing OTP or other-provider identity is intentionally unavailable. An email match, claimed clerkId, metadata role or onboarding flag cannot select another account or promote a role. Issuer changes produce a separate identity mapping. No session token, backend secret, provider payload or personal-data body is logged by this integration; session-bearing DTO/detail `toString` output is redacted.

## Bounds and configuration

- Incoming credential <=16 KiB; header <=2 KiB, kid <=128 characters; subject/session IDs have bounded safe syntax.
- JWKS response <=64 KiB; maximum 16 keys, RSA modulus 2048..8192 bits. Default key TTL five minutes (configurable 1 second..10 minutes).
- Unknown-key refreshes share one in-flight request and are rate bounded by a five-second default cooldown (1 second..1 minute). A rotation during that cooldown may temporarily return 401; retry after the cooldown. Expired keys are not used during refresh failure.
- Remote requests have a three-second default timeout (100 ms..5 seconds), one-second connect timeout, no redirects, eight connections and sixteen pending acquisitions with a one-second acquisition bound. Database lookup/provisioning is also timed out. Revocation checks consume backend provider quota per request; bootstrap currently rechecks during both filter and service authorization. Capacity/availability must be considered before enabling a tenant.
- Runtime provider/database failures use existing safe error envelopes with AUTHENTICATION_FAILED, ACCESS_DENIED or DEPENDENCY_UNAVAILABLE. Missing credentials are 401; rate exhaustion is 429. Other API error behavior is unchanged.

V17 expands the allowed role set only to support constrained mobile UNASSIGNED users and adds server-owned onboarding/version fields. It retains existing buyer/seller profile foreign keys, role exclusivity, audits and unique provider mappings. It forbids provider ADMIN and non-provider UNASSIGNED identities. Future AP-0057 changes to those fields must satisfy existing sensitive-update auditing.

## Verification

Focused unit/HTTP tests cover signature/claim errors, key rotation/cooldown, revoked sessions, wrong subject, latency, metadata/role attacks, bootstrap isolation, suspension, rate limiting and safe dependency failure. PostgreSQL integration tests cover migration constraints, concurrent first login, repeat/restart identity resolution and rollback/retry. Their actual execution results and any blocked checks are recorded in AP-0056; test existence is not a passing integration claim.

The first local test attempt hit Mockito dynamic-attach restrictions on Java 23. Tests can run here with the existing Mockito agent supplied at JVM startup, without removing JaCoCo or changing project test policy:

```sh
JAVA_TOOL_OPTIONS='-javaagent:/absolute/path/to/mockito-core-5.14.2.jar' ./mvnw -B test
```

Use the supported Java 21 toolchain for normal runtime delivery and responsive Docker for `./mvnw -B verify`. No tenant credentials, real sign-in, provider quota or live mobile device integration was exercised by local mocks. This backend increment does not complete F15 or frontend cutover.

### Completed Java21/Docker verification (2026-12-11)

AP-0056 is verified: clean unit run542tests and clean full verification542unit/190integration tests, zero failures/errors, packaging/coverage gates passed. One pre-existing disabled placeholder-resolution context test is skipped in each suite; the related canonical JWT configuration-guard unit test passes. No AP-0056 scenario is skipped. See [pinned results](mobile-contract/ap0056-verification.json).

The opt-in startup regression exposed ambiguous application/audit DatabaseClient injection. Explicitly selecting `databaseClient` fixes it and prevents identities from being wired to the separate audit database. Schema assertions now include migration17 and its bootstrap/provider constraints and existing provider uniqueness index.

Docker could answer daemon queries while container exec/health checks stalled. The supported `docker desktop restart --detach --timeout 30` recovered it; a fresh disposable container started normally and its clock matched the host. Only the interrupted test project's resources were cleaned; no factory reset, broad prune or permanent daemon/power-setting change was used. A clean build regenerated coverage data after the interrupted run. The precise daemon-stall root cause was not established; full container/deployment verification passed after recovery.

Verification used a checksum-verified temporary Temurin21 distribution, without replacing the system JDK. No real Clerk tenant, production deployment or mobile cutover is implied. The feature remains disabled by default; F15 continues with AP-0057/AP-0058.
