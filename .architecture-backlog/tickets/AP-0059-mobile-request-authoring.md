# AP-0059 Align request creation, detail and editing

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F16 Mobile Request Workflows](../features/F16-mobile-request-workflows.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0056](AP-0056-verified-mobile-identity.md), [AP-0068](AP-0068-mobile-credits-and-quotas.md), [AP-0071](AP-0071-mobile-owned-media-uploads.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/request/create.tsx; app/request/[id]/edit.tsx; convex/requests/create.ts; convex/requests/update.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a buyer, create and edit a part request with the vehicle and condition choices offered by mobile.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Support part name, description, complete vehicle make/model/year, new/used/both condition intent and image references with explicit DTO mapping.
2. Resolve the existing vehicle-plus-condition-without-category validation mismatch; every combination offered by the UI is accepted or disabled explicitly, with bounded indexed query plans.
3. Provide owned detail/edit with version checks and agreed edit restrictions after offers or acceptance; edits cannot invalidate accepted commitments silently.
4. Create requests idempotently and expose stable UUID/timestamps/status; invoke the quota policy hook implemented in AP-0068.
5. Image attachment finalization uses owned storage references from AP-0071 rather than trusting arbitrary external URLs.

## Test Scenarios

1. Given each mobile vehicle/condition combination, when creating a request, then it round-trips with the intended matching semantics.
2. Given a duplicate submission, stale edit, foreign request or invalid fields, when sent, then there is one request or a safe explicit failure.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
