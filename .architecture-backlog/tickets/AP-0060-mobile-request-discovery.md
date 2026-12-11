# AP-0060 Provide seller request discovery and screen projections

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F16 Mobile Request Workflows](../features/F16-mobile-request-workflows.md)
- **Linked Tickets:** [AP-0059](AP-0059-mobile-request-authoring.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/(tabs)/index.tsx; app/request/[id].tsx; convex/requests/index.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a seller, find eligible buyer requests; as a buyer, see my request cards and request details.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide separate owned buyer list and authorized seller discovery with bounded cursor pagination, stable ordering and supported search/filter/sort combinations.
2. Return card/detail projections including images, safe buyer summary, offer counts and the current seller offer/tracked deal identifier where authorized.
3. Exclude ineligible, cancelled, removed or completed requests according to the contract, without hiding participant access to historical records.
4. Track views with bounded deduplication and abuse limits; reads and view updates do not load all users or requests into memory.
5. Add indexes and query-plan coverage for supported discovery filters; map empty states and cursor exhaustion to mobile behavior.

## Test Scenarios

1. Given eligible requests and two sellers, when each browses pages, then visibility, filtering and actor-specific offer summaries are correct.
2. Given a forged cursor, forbidden detail ID or repeated view updates, when queried, then bounds, privacy and deduplication are enforced.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
