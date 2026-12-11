# AP-0077 Support chat read cursors and live updates

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F21 Mobile Conversations](../features/F21-mobile-conversations.md)
- **Linked Tickets:** [AP-0076](AP-0076-mobile-private-chat.md), [AP-0073](AP-0073-mobile-notification-inbox.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/chat.ts; app/chat/[id].tsx`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a participant, see unread counts and new messages without losing them during reconnect.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Persist per-participant monotonic read cursors and return per-deal/overall unread counts without full message scans.
2. Marking conversation read also updates related owned chat notification read state according to the contract; duplicate calls do not regress cursors.
3. Emit safe actor-scoped message/read events through the selected event transport with replay/reconciliation rules; event delivery is not a substitute for durable message reads.
4. Bound subscriptions, buffers, retention and retries; disconnect/restart across multiple instances does not lose messages or leak cross-user activity.

## Test Scenarios

1. Given new messages and read actions, when two devices reconnect, then messages remain durable and unread cursors converge.
2. Given duplicate/out-of-order events, another user cursor or overflow, when consumed, then cursors do not regress and clients can reconcile.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
