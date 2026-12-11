# AP-0064 Implement buyer and seller fulfillment confirmation

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F17 Mobile Offers and Fulfillment](../features/F17-mobile-offers-and-fulfillment.md)
- **Linked Tickets:** [AP-0063](AP-0063-mobile-offer-decisions.md), [AP-0067](AP-0067-mobile-commission-settlement.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/deal/[id].tsx; convex/deals/update.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As deal participants, independently confirm fulfillment/receipt so completion happens only after both confirmations.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Add a fulfillment state/record distinct from allocation CLOSED/reserved; define confirmations and timestamps with versioned participant endpoints.
2. Only the owning buyer may confirm receipt and only the owning seller may confirm fulfillment; require an accepted deal and eligible actors.
3. The second confirmation completes fulfillment/request display exactly once and invokes the AP-0067 commission capture hook atomically.
4. Repeated, reversed-order and simultaneous confirmations are idempotent; partial confirmation survives restart and notifications are durable.
5. Reject out-of-sequence operations with stable errors; agreed cancellation/dispute boundaries are explicit and do not fabricate refunds or shipping operations.

## Test Scenarios

1. Given either participant confirms first, when the other confirms, then completion and one capture occur only after both.
2. Given concurrent/repeated confirmation, restart or a nonparticipant, when invoked, then no duplicate completion/charge or unauthorized transition occurs.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
