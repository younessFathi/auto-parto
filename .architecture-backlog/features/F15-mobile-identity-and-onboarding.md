# F15 Mobile Identity and Onboarding

- **Status:** Proposed
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Support the existing sign-in, onboarding, profile and seller-store journeys with server-owned identities and roles.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0056 Connect mobile sign-in to canonical backend identity](../tickets/AP-0056-verified-mobile-identity.md): Blocked; not started.
- [AP-0057 Support profile onboarding and language settings](../tickets/AP-0057-mobile-profile-onboarding.md): Blocked; not started.
- [AP-0058 Support seller store setup and public store views](../tickets/AP-0058-mobile-seller-store.md): Blocked; not started.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.
