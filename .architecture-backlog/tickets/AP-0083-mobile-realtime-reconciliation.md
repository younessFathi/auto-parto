# AP-0083 Replace Convex live queries with bounded reconciliation

- **Status:** Blocked
- **Type:** Technical Enhancement
- **Feature:** [F23 Mobile Integration and Release](../features/F23-mobile-integration-and-release.md)
- **Linked Tickets:** [AP-0065](AP-0065-mobile-tracking-history.md), [AP-0073](AP-0073-mobile-notification-inbox.md), [AP-0077](AP-0077-mobile-chat-unread-events.md), [AP-0081](AP-0081-mobile-api-client-foundation.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `Convex useQuery consumers; backend notification SSE`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

Keep screens current after replacing Convex subscriptions with Java reads and events.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Define actor-scoped event types for request/offer/confirmation/wallet/chat/inbox changes; distinguish them from optional user notifications.
2. Use the agreed SSE/polling transport with bounded connections, buffers, backoff and lifecycle-aware teardown; do not introduce WebSockets without demonstrated need.
3. Invalidate/refetch affected cursor-paged queries and badge counts after mutations, events, app foreground and reconnect; missed/expired cursors trigger full bounded reconciliation.
4. Enforce event ownership and multi-instance delivery/recovery; duplicate/out-of-order events must not apply money/state changes in the client.

## Test Scenarios

1. Given mutations from a second device, when events/foreground refresh occur, then lists, wallet and badges converge to server state.
2. Given disconnect, replay duplicates, missed cursor or cross-user event, when reconnecting, then bounded reconciliation recovers without leaks or duplicate side effects.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
