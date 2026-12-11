# AP-0085 Prepare the tested integration and developer handoff

- **Status:** Blocked
- **Type:** Technical Enhancement
- **Feature:** [F23 Mobile Integration and Release](../features/F23-mobile-integration-and-release.md)
- **Linked Tickets:** [AP-0084](AP-0084-mobile-end-to-end-parity.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `README.md; deployment/runtime guidance; both repositories`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

Provide reproducible local/staging integration setup and a safe release handoff for the Java-backed mobile client.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Document emulator/device-reachable API addresses, HTTPS/trust, identity redirect/issuer/audience, push credentials and storage configuration via safe environment examples.
2. Keep PostgreSQL private, Redis recoverable, storage behind its abstraction and secrets in the approved mechanism; retain health/SSE proxy/resource-limit behavior.
3. Provide a nonproduction smoke runbook, synthetic fixtures, reservation/inbox/chat recovery checks and frontend/backend contract-version compatibility guidance.
4. Document cutover/rollback: never resume independent Convex business writes against diverged state; preserve ledger/audit data and fail closed on incompatible versions.
5. Obtain coder/reviewer/DevOps evidence for exact implementation candidates and CI before final human review; this ticket does not authorize merge, real funding, provider accounts or production deployment.

## Test Scenarios

1. Given a clean nonproduction environment, when the runbook is followed, then the two pinned candidates complete a smoke journey.
2. Given unavailable dependencies or rollback, when the runbook is used, then services fail safely and no split-brain or data-destructive reset occurs.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
