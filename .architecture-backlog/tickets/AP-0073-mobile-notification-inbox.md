# AP-0073 Provide persistent notification inbox and read state

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F20 Mobile Notifications](../features/F20-mobile-notifications.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0056](AP-0056-verified-mobile-identity.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/notifications/index.tsx; convex/notifications.ts; backend VersionedNotificationController`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a user, read notifications, see an unread badge and mark individual/entity/all notifications read.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide owned cursor-paged inbox, unread count, mark-one, mark-entity and bounded mark-all APIs with stable IDs, timestamps and event type.
2. Persist read state independently of SSE delivery acknowledgement/replay; reconnect does not recreate unread items or lose inbox history.
3. Return localized message keys/parameters and safe entity references for deal/request/chat deep links; stale/deleted targets have explicit behavior.
4. Produce notification records/intents from the existing durable outbox with deduplication; preserve cross-user isolation and documented retention.

## Test Scenarios

1. Given multiple unread items, when individual/entity/all read actions repeat, then counts and list flags agree.
2. Given duplicate outbox delivery, another user notification ID or reconnect, when processed, then no duplicate inbox item or private read occurs.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
