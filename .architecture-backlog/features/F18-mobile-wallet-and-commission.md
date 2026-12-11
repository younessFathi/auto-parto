# F18 Mobile Wallet and Commission

- **Status:** Proposed
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Provide exact-money balances, commission reservations, quotas and trusted funding journeys used by mobile.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0066 Reserve and adjust seller commission safely](../tickets/AP-0066-mobile-commission-reservations.md): Blocked; not started.
- [AP-0067 Release and capture commission through lifecycle events](../tickets/AP-0067-mobile-commission-settlement.md): Blocked; not started.
- [AP-0068 Implement welcome credit and daily activity limits](../tickets/AP-0068-mobile-credits-and-quotas.md): Blocked; not started.
- [AP-0069 Support bank/manual top-up submission and status](../tickets/AP-0069-mobile-bank-topups.md): Blocked; not started.
- [AP-0070 Support administrator-issued recharge tokens](../tickets/AP-0070-mobile-recharge-tokens.md): Blocked; not started.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.
