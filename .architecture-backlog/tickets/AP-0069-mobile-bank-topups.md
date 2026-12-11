# AP-0069 Support bank/manual top-up submission and status

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F18 Mobile Wallet and Commission](../features/F18-mobile-wallet-and-commission.md)
- **Linked Tickets:** [AP-0055](AP-0055-mobile-integration-baseline.md), [AP-0056](AP-0056-verified-mobile-identity.md), [AP-0066](AP-0066-mobile-commission-reservations.md), [AP-0071](AP-0071-mobile-owned-media-uploads.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/wallet/transfer.tsx; convex/wallet.ts; convex/settings.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a seller, submit a top-up request, attach evidence and track its confirmation without being able to credit my own wallet.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide validated top-up creation/list/detail with bounded amounts, currency, reference, proof reference, channel and agreed pending/approved/rejected/expired states.
2. Expose approved bank-transfer/support instructions from protected configuration; do not hard-code real account details or collect unnecessary identity/card data.
3. Reuse AP-0050 administrator-confirmed globally unique funding evidence and idempotent ledger credit; client submission or screenshot is never payment proof.
4. Validate proof ownership and privileged review access; competing admin confirmation/rejection and repeated references cannot double-fund.
5. Map observed card/tashilat/voucher options explicitly as supported manual channels or disabled capabilities; do not imply a card gateway, settlement integration or real-money provider.

## Test Scenarios

1. Given a pending top-up, when an authorized admin verifies and confirms evidence, then one credit and visible status result.
2. Given repeated references, seller self-approval, foreign proof or failed ledger update, when processed, then no unauthorized/partial credit occurs.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
