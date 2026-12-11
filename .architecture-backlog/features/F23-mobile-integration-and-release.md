# F23 Mobile Integration and Release

- **Status:** Proposed
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Replace active Convex data calls, retain required mobile UX and prove the Java-backed journeys end to end.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0081 Build the typed mobile Java API client](../tickets/AP-0081-mobile-api-client-foundation.md): Blocked; not started.
- [AP-0082 Replace active mobile business calls with Java APIs](../tickets/AP-0082-mobile-convex-cutover.md): Blocked; not started.
- [AP-0083 Replace Convex live queries with bounded reconciliation](../tickets/AP-0083-mobile-realtime-reconciliation.md): Blocked; not started.
- [AP-0084 Verify complete mobile/backend workflow parity](../tickets/AP-0084-mobile-end-to-end-parity.md): Blocked; not started.
- [AP-0085 Prepare the tested integration and developer handoff](../tickets/AP-0085-mobile-integration-operational-handoff.md): Blocked; not started.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.
