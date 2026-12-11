# AP-0056 Connect mobile sign-in to canonical backend identity

- **Status:** In Progress
- **Type:** User Story
- **Feature:** [F15 Mobile Identity and Onboarding](../features/F15-mobile-identity-and-onboarding.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0055](AP-0055-mobile-integration-baseline.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `providers/ClerkAndConvexProvider.tsx; app/(auth)/sign-in.tsx; convex/auth.config.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P0 — foundation
- **Implementation:** Backend increment implemented; unit/HTTP checks pass. PostgreSQL integration and supported-toolchain verification remain pending. User explicitly requested no specialist delegation and a separate task commit.

## Description

As a mobile buyer or seller, sign in through the existing user journey and receive access to the correct Java identity.

## Dependencies and boundaries

AP-0054 and AP-0055 are complete. Ready for the next implementation increment after the requested human review of F14; no implementation has started.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Implement the AP-0054 identity decision; if retaining Clerk, verify issuer, audience, signature, expiry and key rotation server-side and uniquely map provider subject to an application UUID.
2. Provision or resolve the same identity idempotently on concurrent first login; derive identity from verified credentials, never a supplied clerkId or email alone.
3. Assign only allowed onboarding roles; ignore client-controlled administrator metadata and prevent unsafe role escalation or identity takeover.
4. Expose session/current-user bootstrap with onboarding and suspension state; expired, revoked or invalid credentials fail consistently with safe 401/403 responses.
5. Preserve the canonical principal, existing OTP/admin security boundaries and rate limits; document coexistence or removal of old auth paths.

## Test Scenarios

1. Given valid first and repeated sign-ins, when bootstrap runs, then one canonical identity and correct role are returned.
2. Given forged metadata, wrong issuer/audience, expired token or concurrent provisioning, when access is attempted, then escalation is denied and duplicate identities are not created.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.

## Implementation evidence (2026-12-11)

- Added opt-in verified Clerk session-bound credential exchange and canonical current-user bootstrap; canonical JWT signer, OTP and admin flows retained.
- Added V17 constrained UNASSIGNED identities, issuer/subject digest mapping, transaction-scoped first-login serialization, server-owned onboarding/version flags and existing creation audits. No email auto-link, metadata promotion or provider ADMIN.
- Mobile tokens recheck provider session and persisted role/status on protected requests. Incomplete users are limited to bootstrap/onboarding; suspended users may only read bootstrap. Key refresh, requests, pools and database lookups are bounded; secrets/session values are redacted.
- [Configuration, API and security documentation](../../docs/mobile-authentication.md); design OpenAPI distinguishes these two opt-in implemented endpoints from future targets. Mobile screens remain unchanged pending client-integration tickets.

### Verification

- First focused attempt: Mockito dynamic attachment unavailable on host Java23; no implementation failure inferred from that tooling error. Explicit startup Mockito agent retains JaCoCo and project assertions.
- Focused checks passed:77tests,0failures/errors/skips; final full `./mvnw -B test` with the startup agent passed:541tests,0failures,0errors,1pre-existing skip. Log `/private/tmp/ap0056-unit-final.log`. Test sources compiled at release21 on Java23.
- New `MobileIdentityRepositoryIT` specifies concurrent first login/restart, mapping separation, transaction rollback/retry and role constraints. It has NOT run: Docker version probes timed out after8seconds, including after opening Desktop. No containers/data were reset. `./mvnw -B verify` therefore remains unrun; no full integration or supported-Java21 result is claimed.
- Contract/source validator and whitespace checks pass. No real Clerk tenant/credentials, provider calls or device flow were exercised.

### Remaining completion gate

Keep AP-0056 In Progress until Docker is responsive, the PostgreSQL tests and full verify suite pass under the supported Java21 toolchain, and required skipped-case limitations are reconciled. This commit is for the user's requested review, not a Done/production claim. F15 remains In Progress; AP-0057/AP-0058 are not started.
