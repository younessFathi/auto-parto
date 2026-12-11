# F16 Mobile Request Workflows

- **Status:** Proposed
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Support buyer request authoring and seller discovery, plus safe cancellation and removal.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0059 Align request creation, detail and editing](../tickets/AP-0059-mobile-request-authoring.md): Blocked; not started.
- [AP-0060 Provide seller request discovery and screen projections](../tickets/AP-0060-mobile-request-discovery.md): Blocked; not started.
- [AP-0061 Make request cancellation and removal consistent](../tickets/AP-0061-mobile-request-cancellation-removal.md): Blocked; not started.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.
