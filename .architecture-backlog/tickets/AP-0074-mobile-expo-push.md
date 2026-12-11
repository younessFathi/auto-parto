# AP-0074 Deliver compatible mobile push and deep links

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F20 Mobile Notifications](../features/F20-mobile-notifications.md)
- **Linked Tickets:** [AP-0056](AP-0056-verified-mobile-identity.md), [AP-0073](AP-0073-mobile-notification-inbox.md), [AP-0075](AP-0075-mobile-notification-preferences.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `hooks/usePushNotifications.ts; convex/notificationUtils.ts; existing FCM delivery`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a mobile user, receive push notifications and open the related authorized screen.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Record the chosen push path: an Expo gateway adapter for existing Expo tokens, or a tested native-token client change. Never pass an Expo token directly to FCM as a native token.
2. Provide owned multi-device registration/removal with provider/platform metadata; sign-out/reassignment cannot send the previous user private content.
3. Deliver entityType/entityId/notificationId compatible with mobile routing, safe localization and preferences; payloads are bounded and avoid sensitive content.
4. Reuse bounded durable retry/dead-letter behavior, handle revoked/invalid tokens and provider outages, and distinguish provider acceptance from guaranteed device display.

## Test Scenarios

1. Given registered devices, when a notification arrives and is opened, then the correct authorized screen/read state is reached.
2. Given sign-out, invalid token, duplicate provider response or outage, when delivery retries, then registration isolation and bounded recovery hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
