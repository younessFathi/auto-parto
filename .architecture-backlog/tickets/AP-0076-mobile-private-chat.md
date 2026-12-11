# AP-0076 Provide participant-only deal conversations and messages

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F21 Mobile Conversations](../features/F21-mobile-conversations.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0056](AP-0056-verified-mobile-identity.md), [AP-0062](AP-0062-mobile-rich-offers.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/chat/[id].tsx; convex/chat.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a buyer or seller, exchange messages with the other participant in a deal.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide one conversation per deal, authorized detail and cursor-paged messages; creation is idempotent and role/state eligibility follows the contract.
2. Send bounded validated text with a client message idempotency key, stable message UUID and server timestamp; sender identity comes only from authentication.
3. Commit message and notification intent consistently; order is deterministic under concurrent sends and messages survive restart.
4. Enforce participant ownership, suspension, rate limits and agreed lifecycle retention; reject access through guessed conversation or deal identifiers.

## Test Scenarios

1. Given eligible participants, when both send/retry messages, then one ordered durable conversation and no duplicate messages result.
2. Given a nonparticipant, oversized message, expired eligibility or dependency failure, when sending/reading, then privacy and atomicity hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
