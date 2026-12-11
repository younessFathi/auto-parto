# AP-0070 Support administrator-issued recharge tokens

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F18 Mobile Wallet and Commission](../features/F18-mobile-wallet-and-commission.md)
- **Linked Tickets:** [AP-0055](AP-0055-mobile-integration-baseline.md), [AP-0056](AP-0056-verified-mobile-identity.md), [AP-0066](AP-0066-mobile-commission-reservations.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/wallet.ts; convex/walletLogic.ts; app/wallet/index.tsx`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a seller, redeem an authorized recharge token once and see its ledger entry.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide bounded administrator issuance and owned redemption using cryptographically random tokens, hashed storage and no plaintext token logging.
2. Apply agreed denomination, currency, expiry (observed 30 days), revocation and maximum-wallet rules; expose only safe errors and token metadata.
3. Redemption consumes the token and credits through a distinct trusted authority in one idempotent transaction; replay cannot produce a second credit.
4. Rate-limit guessing and bulk issuance; ordinary sellers cannot mint tokens, enumerate token validity or redeem on behalf of another identity.

## Test Scenarios

1. Given a valid token, when redeemed/retried concurrently, then exactly one wallet credit occurs with documented replay response.
2. Given expired/revoked/guessed tokens, unauthorized issuance or a failed transaction, when submitted, then credits are denied and token consumption remains consistent.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
