# AP-0056 Connect mobile sign-in to canonical backend identity

- **Status:** Ready
- **Type:** User Story
- **Feature:** [F15 Mobile Identity and Onboarding](../features/F15-mobile-identity-and-onboarding.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0055](AP-0055-mobile-integration-baseline.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `providers/ClerkAndConvexProvider.tsx; app/(auth)/sign-in.tsx; convex/auth.config.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P0 — foundation
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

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
