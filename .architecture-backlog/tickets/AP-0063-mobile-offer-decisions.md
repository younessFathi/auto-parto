# AP-0063 Align buyer decisions and competing-offer outcomes

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F17 Mobile Offers and Fulfillment](../features/F17-mobile-offers-and-fulfillment.md)
- **Linked Tickets:** [AP-0055](AP-0055-mobile-integration-baseline.md), [AP-0062](AP-0062-mobile-rich-offers.md), [AP-0067](AP-0067-mobile-commission-settlement.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/deals/update.ts; existing AP-0051/AP-0052 behavior`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a buyer, accept or reject seller offers with a single consistent result across the request, participants and competing offers.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Reuse recipient-only accept/reject and existing target-first transaction locking; do not reimplement F13 as missing work.
2. Accept at most one offer per request, reject pending competitors and expose selected-offer/allocation state without claiming fulfillment is complete.
3. Expose stable idempotent decisions and optimistic conflict responses suitable for retry/refetch in mobile.
4. Emit notification intents and coordinate competitor/rejected-offer hold release through AP-0067; no charge is captured on acceptance under the target policy.

## Test Scenarios

1. Given two simultaneous acceptances, when committed, then exactly one wins and all projections/competitors agree.
2. Given the offer creator, stale version or repeated accepted decision, when called, then authority and documented replay behavior hold without duplicate side effects.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
