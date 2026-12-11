# AP-0065 Provide truthful tracking, history and dashboard counts

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F17 Mobile Offers and Fulfillment](../features/F17-mobile-offers-and-fulfillment.md)
- **Linked Tickets:** [AP-0060](AP-0060-mobile-request-discovery.md), [AP-0062](AP-0062-mobile-rich-offers.md), [AP-0064](AP-0064-mobile-dual-confirmation.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/request/[id]/track.tsx; app/history/index.tsx; convex/requestTimeline.ts; convex/history.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a participant, track what actually happened and find completed/cancelled activity consistently across screens.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Build bounded actor-scoped history/tracking endpoints from persisted business events and timestamps, including confirmations and decision outcomes.
2. Define status mapping for awaiting_for_sellers, picked_by_sellers, accepted, completed, cancelled and rejected; allocation close is not fulfillment completion.
3. Return consistent request/deal/history counts and selected deal summaries without per-row N+1 queries or full table collection.
4. Do not label off-platform payment or delivery as verified merely because an offer was accepted or a confirmation exists; define the mobile payment timeline wording in the contract.

## Test Scenarios

1. Given pending, accepted, partially confirmed, completed and cancelled examples, when history/tracking loads, then only actual events appear in order.
2. Given another participant history ID or concurrent updates, when paged/refreshed, then privacy and consistent counts hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
