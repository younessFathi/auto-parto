# AP-0068 Implement welcome credit and daily activity limits

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F18 Mobile Wallet and Commission](../features/F18-mobile-wallet-and-commission.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0056](AP-0056-verified-mobile-identity.md), [AP-0066](AP-0066-mobile-commission-reservations.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/wallet.ts; convex/walletLogic.ts; convex/appConfig.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a user, see my remaining daily activity and, if eligible, receive the seller welcome credit once.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Implement the agreed default three buyer requests/day and three seller offers/day with Africa/Casablanca calendar boundaries and explicit configurable bounds.
2. Enforce quotas atomically with successful creates, including concurrent retries and documented deletion/cancellation counting rules; clients cannot reset usage.
3. Issue the observed 20 MAD welcome credit at most once per eligible seller using a distinct trusted promotional ledger authority; grant/dismiss flags persist.
4. Return minimum balance, commission rate, limits, used/remaining and welcome state in wallet/bootstrap responses; enforce the agreed minimum 20 MAD and exact maximum-wallet/top-up semantics.
5. Use authoritative persistence or recoverable bounded projections; app/Redis restart must not restore consumed quota or regrant credit.

## Test Scenarios

1. Given parallel creates at the daily limit, when committed, then only the allowed number succeed and retries do not consume extra quota.
2. Given midnight/timezone boundaries, restarts or repeated welcome claims, when evaluated, then quota reset and single credit remain correct.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
