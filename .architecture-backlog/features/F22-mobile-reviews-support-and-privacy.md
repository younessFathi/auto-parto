# F22 Mobile Reviews, Support and Privacy

- **Status:** Proposed
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Complete store ratings, help requests and the security/settings interactions visible in mobile.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0078 Provide completed-deal reviews and store ratings](../tickets/AP-0078-mobile-reviews-ratings.md): Blocked; not started.
- [AP-0079 Support the mobile help and contact workflow](../tickets/AP-0079-mobile-help-support.md): Blocked; not started.
- [AP-0080 Align settings, suspension and account privacy behavior](../tickets/AP-0080-mobile-account-security-privacy.md): Blocked; not started.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.
