# AP-0061 Make request cancellation and removal consistent

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F16 Mobile Request Workflows](../features/F16-mobile-request-workflows.md)
- **Linked Tickets:** [AP-0059](AP-0059-mobile-request-authoring.md), [AP-0067](AP-0067-mobile-commission-settlement.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/requests/update.ts; app/request/[id].tsx`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a buyer, cancel or remove an eligible request without leaving open offers, money reservations or private attachments behind.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Implement the AP-0054 rules for cancellation/removal before and after acceptance/completion; protect accepted commitments from unilateral destructive deletion.
2. Reject affected pending offers and release their commission holds exactly once through the shared transactional hooks; retain financial/audit history.
3. Define logical removal versus physical cleanup for requests, offer content, chat and media; durable cleanup is bounded, retryable and restart-safe.
4. Enforce ownership, expected versions and idempotent retries; record participant notification intents in the same business transaction.

## Test Scenarios

1. Given a removable request with pending offers/holds, when cancelled twice, then no offers remain active and each hold is released once.
2. Given concurrent acceptance, cleanup failure or an unrelated buyer, when removal is attempted, then commitments/history remain consistent and cleanup can recover.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
