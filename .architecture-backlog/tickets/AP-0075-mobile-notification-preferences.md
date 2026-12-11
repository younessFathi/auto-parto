# AP-0075 Map mobile notification categories and language

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F20 Mobile Notifications](../features/F20-mobile-notifications.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0057](AP-0057-mobile-profile-onboarding.md), [AP-0073](AP-0073-mobile-notification-inbox.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/Settings/index.tsx; convex/notifications.ts; existing AP-0053`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a user, configure deals, requests, messages and system notifications in my preferred language.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Map mobile category toggles onto existing channel-and-type preference enforcement, introducing explicit types where needed instead of bypassing AP-0053.
2. Record defaults, mandatory versus optional messages, en/fr/ar locale fallback and persistence; authentication OTP remains outside optional business notification settings.
3. Apply current settings at actual inbox/SSE/push delivery according to the agreed semantics, including queued/retried sends and lookup failures.
4. Use owned read/update APIs and reject unknown categories; never silently map a message category to marketing or broaden notification recipients.

## Test Scenarios

1. Given disabled category/channel and pending delivery, when preferences change before send, then documented delivery policy is enforced.
2. Given unsupported keys/locales, preference-store failure or another user ID, when processed, then safe rejection/retry and ownership hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
