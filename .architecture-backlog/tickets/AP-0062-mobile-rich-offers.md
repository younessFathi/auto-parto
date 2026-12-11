# AP-0062 Support rich offer creation, editing and lists

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F17 Mobile Offers and Fulfillment](../features/F17-mobile-offers-and-fulfillment.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0056](AP-0056-verified-mobile-identity.md), [AP-0059](AP-0059-mobile-request-authoring.md), [AP-0066](AP-0066-mobile-commission-reservations.md), [AP-0068](AP-0068-mobile-credits-and-quotas.md), [AP-0071](AP-0071-mobile-owned-media-uploads.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/deal/create.tsx; app/deal/[id]/edit.tsx; convex/deals/create.ts; convex/deals/index.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a seller, publish a complete offer for a buyer request and manage it from my store/deals screens.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Extend the existing request-offer model with title, description, condition, compatibility, warranty, location, delivery option/estimate, bounded specifications and image references.
2. Expose offer detail, offers-for-request, current-seller offer, seller store offers and my-deals pages with actor visibility and bounded cursors.
3. Preserve exact currency/minor units, return expectedVersion and acceptance identifiers, and map active/PENDING without inventing completed state.
4. Enforce one active/accepted seller offer per request, eligible request state and edit restrictions; duplicate creation/edit is idempotent and concurrent safe.
5. Integrate reservation/adjustment and quota hooks from AP-0066/AP-0068 before enabling offer writes in the release; attachment ownership uses AP-0071.

## Test Scenarios

1. Given an eligible seller/request, when a rich offer is created and edited, then all screen fields round-trip and lists agree.
2. Given simultaneous duplicate offers, edits after acceptance or foreign image references, when submitted, then uniqueness, versioning and ownership hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
