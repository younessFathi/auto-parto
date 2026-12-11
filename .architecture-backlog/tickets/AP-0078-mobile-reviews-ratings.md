# AP-0078 Provide completed-deal reviews and store ratings

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F22 Mobile Reviews, Support and Privacy](../features/F22-mobile-reviews-support-and-privacy.md)
- **Linked Tickets:** [AP-0058](AP-0058-mobile-seller-store.md), [AP-0064](AP-0064-mobile-dual-confirmation.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/deal/[id]/review.tsx; convex/reviews.ts; app/(tabs)/store.tsx`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As the buyer of a completed deal, review the seller; as a visitor, read store ratings.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Allow only the deal buyer to create one review after completed fulfillment; validate integer rating 1..5 and bounded optional comment.
2. Expose bounded store review pages and count/average aggregates with public-safe reviewer metadata and documented rounding/display.
3. Persist review uniqueness and aggregate changes atomically; duplicate retries cannot change the count or create multiple reviews.
4. Honor agreed visibility/moderation/account-removal policy and suspension; do not infer completed eligibility from accepted offers alone.

## Test Scenarios

1. Given a completed deal, when its buyer submits and retries, then one review and correct aggregate result.
2. Given an accepted-only deal, different buyer, invalid rating or concurrent duplicate, when submitted, then eligibility and aggregate integrity hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
