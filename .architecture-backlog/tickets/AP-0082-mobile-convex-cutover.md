# AP-0082 Replace active mobile business calls with Java APIs

- **Status:** Blocked
- **Type:** Technical Enhancement
- **Feature:** [F23 Mobile Integration and Release](../features/F23-mobile-integration-and-release.md)
- **Linked Tickets:** [AP-0057](AP-0057-mobile-profile-onboarding.md), [AP-0058](AP-0058-mobile-seller-store.md), [AP-0060](AP-0060-mobile-request-discovery.md), [AP-0061](AP-0061-mobile-request-cancellation-removal.md), [AP-0063](AP-0063-mobile-offer-decisions.md), [AP-0064](AP-0064-mobile-dual-confirmation.md), [AP-0065](AP-0065-mobile-tracking-history.md), [AP-0067](AP-0067-mobile-commission-settlement.md), [AP-0068](AP-0068-mobile-credits-and-quotas.md), [AP-0069](AP-0069-mobile-bank-topups.md), [AP-0070](AP-0070-mobile-recharge-tokens.md), [AP-0072](AP-0072-mobile-media-delivery.md), [AP-0074](AP-0074-mobile-expo-push.md), [AP-0075](AP-0075-mobile-notification-preferences.md), [AP-0077](AP-0077-mobile-chat-unread-events.md), [AP-0078](AP-0078-mobile-reviews-ratings.md), [AP-0079](AP-0079-mobile-help-support.md), [AP-0080](AP-0080-mobile-account-security-privacy.md), [AP-0081](AP-0081-mobile-api-client-foundation.md), [AP-0083](AP-0083-mobile-realtime-reconciliation.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/; convex/; providers/ClerkAndConvexProvider.tsx`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a user, complete the existing mobile journeys using the Java backend as the single business-data authority.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Replace every active screen query/mutation/action and data-provider dependency identified by AP-0054; retaining Clerk for identity must not retain Convex business writes.
2. Connect requests/offers/store/profile/wallet/history/chat/reviews/support/settings/files/inbox and badges, including draft/edit, sign-out and interrupted onboarding.
3. Replace Convex-specific IDs/cache assumptions with Java UUIDs, cursor pages and event-driven invalidation; preserve navigation/deep-link behavior.
4. Disable old business writes at cutover to avoid split-brain state; supply synthetic development fixtures and documented reset/import choice. No production migration is presumed.
5. Record completion in the screen contract matrix; any intentionally deferred screen requires an explicit scope decision and cannot be called full parity.

## Test Scenarios

1. Given the full screen inventory, when used with Convex business access disabled, then all in-scope workflows work against Java.
2. Given stale cache, retry, sign-out/sign-in or deep link, when navigation resumes, then actor data stays isolated and no fallback business writes occur.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
