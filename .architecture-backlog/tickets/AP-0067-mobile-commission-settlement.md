# AP-0067 Release and capture commission through lifecycle events

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F18 Mobile Wallet and Commission](../features/F18-mobile-wallet-and-commission.md)
- **Linked Tickets:** [AP-0066](AP-0066-mobile-commission-reservations.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/wallet.ts; convex/deals/update.ts; convex/requests/update.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a seller, have commission released for unsuccessful offers and charged once for a completed deal.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide shared transaction-safe release/capture hooks keyed by offer and event; integrate request cancellation/removal, rejection, competing-offer rejection and expiry.
2. Capture only after both participant confirmations; acceptance alone never debits commission under the target policy.
3. All transition, ledger, reservation and notification-intent changes are atomic or use an explicitly specified recoverable state machine with no contradictory public outcome.
4. Retries, concurrent cancellation/acceptance/confirmation and worker restart cannot double-charge, double-release or produce negative reserved amounts.
5. Document reservation expiry policy and recovery/reconciliation runbook; preserve immutable financial history and existing trusted funding controls.

## Test Scenarios

1. Given rejected/expired/cancelled offers, when hooks repeat, then one release occurs and no capture occurs.
2. Given both confirmations and crash/retry/concurrency, when completed, then exactly one capture occurs with matching ledger and fulfillment state.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
