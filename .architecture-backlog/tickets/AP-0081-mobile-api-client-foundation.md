# AP-0081 Build the typed mobile Java API client

- **Status:** Blocked
- **Type:** Technical Enhancement
- **Feature:** [F23 Mobile Integration and Release](../features/F23-mobile-integration-and-release.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0056](AP-0056-verified-mobile-identity.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `lib/api/client.ts; lib/api/hooks.ts; lib/api/types.ts; providers/ClerkAndConvexProvider.tsx`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

Create the mobile transport and DTO adapters required to consume Java APIs without changing the intended screens.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Use validated environment-specific base URLs, verified credentials and safe 401/403 session handling; no placeholder URL or empty-token interceptor remains in the active path.
2. Generate or validate typed DTOs against OpenAPI and map UUIDs, timestamps, cursors, expectedVersion, nullable fields and enums explicitly.
3. Convert displayed MAD decimal strings to/from integer minor units exactly; do not route financial values through floating-point calculations.
4. Handle loading, empty, validation, conflict, quota, insufficient-funds, retry and offline states with stable backend error codes; preserve server request IDs for support.
5. Apply timeouts/cancellation and safe idempotent retries; mutation retries reuse idempotency keys and never blindly repeat a financial operation.

## Test Scenarios

1. Given valid/error/conflict API fixtures, when adapters run, then typed screen data and actionable UI errors result.
2. Given 100 MAD, fractional/overflow inputs, expired session or repeated timeout, when processed, then exact units, safe validation and idempotency hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
