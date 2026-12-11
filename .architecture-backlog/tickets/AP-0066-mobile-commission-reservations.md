# AP-0066 Reserve and adjust seller commission safely

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F18 Mobile Wallet and Commission](../features/F18-mobile-wallet-and-commission.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0055](AP-0055-mobile-integration-baseline.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/wallet.ts; convex/walletLogic.ts; existing wallet ledger`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a seller, see available versus reserved funds and reserve the commission required to make an offer.

## Dependencies and boundaries

AP-0054/AP-0055 are complete. D05 maximum-wallet/funding-cap semantics still affect the wallet write invariant; keep this ticket Blocked until that policy is resolved.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Extend the existing ledger/wallet with auditable per-offer reservations and total/reserved/available balances using integer minor units and currency.
2. Calculate 5% using the agreed exact rounding rule; document 100 MAD = 10000 minor units and a 5 MAD commission = 500 minor units.
3. Create an offer and its hold together; editing its price adjusts the hold atomically and insufficient availability rolls back the entire write.
4. Use locks/constraints and idempotency to prevent overspending, duplicate holds or mismatch between reservations and aggregate balance.
5. Provide owned wallet/reservation read models and reconciliation invariants; do not create a payment processor or transfer the part purchase price.

## Test Scenarios

1. Given sufficient balance, when offers are created/edited, then exact available/reserved balances and ledger audit agree.
2. Given concurrent offers, overflow, insufficient balance or transaction failure, when reserving, then funds cannot be overspent and partial offers/holds do not remain.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
