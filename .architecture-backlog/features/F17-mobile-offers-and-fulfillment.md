# F17 Mobile Offers and Fulfillment

- **Status:** Proposed
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Support rich seller offers, buyer decisions, separate fulfillment confirmation, tracking and history.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0062 Support rich offer creation, editing and lists](../tickets/AP-0062-mobile-rich-offers.md): Blocked; not started.
- [AP-0063 Align buyer decisions and competing-offer outcomes](../tickets/AP-0063-mobile-offer-decisions.md): Blocked; not started.
- [AP-0064 Implement buyer and seller fulfillment confirmation](../tickets/AP-0064-mobile-dual-confirmation.md): Blocked; not started.
- [AP-0065 Provide truthful tracking, history and dashboard counts](../tickets/AP-0065-mobile-tracking-history.md): Blocked; not started.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.
