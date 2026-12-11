# AP-0084 Verify complete mobile/backend workflow parity

- **Status:** Blocked
- **Type:** Technical Enhancement
- **Feature:** [F23 Mobile Integration and Release](../features/F23-mobile-integration-and-release.md)
- **Linked Tickets:** [AP-0082](AP-0082-mobile-convex-cutover.md), [AP-0083](AP-0083-mobile-realtime-reconciliation.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `frontend-alignment/contract-matrix.md; both repositories test suites`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

Prove the full mobile journey on the selected Java backend candidate with reproducible automated tests.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Automate buyer onboarding/request, seller onboarding/store/funding/offer, buyer decision, two confirmations, commission capture and history/review with separate identities.
2. Cover competing sellers, rejection/cancellation release, offer editing/hold adjustment, quota exhaustion, top-up/token replay, inbox/read/push routing, chat and support.
3. Cover invalid/expired sessions, role/ownership attacks, exact-money boundaries, stale versions, concurrent accept/confirm, provider/storage failures and process restart/reconnect.
4. Run focused backend tests, ./mvnw -B test and Docker-backed ./mvnw -B verify plus applicable mobile type/lint/unit/device tests; record actual commands/results and all skips.
5. Attach evidence for exact backend/mobile SHAs and update the contract matrix; incomplete criteria or unavailable required verification keep the initiative incomplete.

## Test Scenarios

1. Given a fresh seeded environment, when the automated parity journey runs, then all screens reflect consistent durable outcomes.
2. Given failure/concurrency/restart injection, when recovered, then no double funding/capture, unauthorized data or unrecoverable workflow remains.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
