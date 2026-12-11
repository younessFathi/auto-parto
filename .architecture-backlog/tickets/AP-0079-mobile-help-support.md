# AP-0079 Support the mobile help and contact workflow

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F22 Mobile Reviews, Support and Privacy](../features/F22-mobile-reviews-support-and-privacy.md)
- **Linked Tickets:** [AP-0056](AP-0056-verified-mobile-identity.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/HelpSupport/index.tsx; convex/support.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a user, submit a help request and receive a stable acknowledgement.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide authenticated bounded support submission with the screen fields and server-owned identity/contact references.
2. Validate lengths and allowed categories, rate-limit abuse and use idempotency to avoid duplicate submissions after network retries.
3. Persist requests durably with safe identifiers; any operator notification is a retryable intent and must not leak support text into application logs.
4. Document the authorized operator retrieval path needed to handle requests; no unrelated admin dashboard or automatic external messaging is implied.

## Test Scenarios

1. Given a valid support request, when submitted/retried, then one durable acknowledgement results.
2. Given excessive/invalid submissions or notification dependency failure, when submitted, then limits apply and durable requests are not silently lost.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
