# F20 Mobile Notifications

- **Status:** Proposed
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Provide an owned inbox, compatible push delivery and category/language preferences.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0073 Provide persistent notification inbox and read state](../tickets/AP-0073-mobile-notification-inbox.md): Blocked; not started.
- [AP-0074 Deliver compatible mobile push and deep links](../tickets/AP-0074-mobile-expo-push.md): Blocked; not started.
- [AP-0075 Map mobile notification categories and language](../tickets/AP-0075-mobile-notification-preferences.md): Blocked; not started.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.
