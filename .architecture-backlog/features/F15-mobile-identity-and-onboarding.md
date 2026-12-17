# F15 Mobile Identity and Onboarding

- **Status:** In Progress
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. User authorized starting F15 with AP-0056 on 2026-12-11, explicitly without coder/reviewer/DevOps delegation and with separate task commits.

## Goal and architecture

Support the existing sign-in, onboarding, profile and seller-store journeys with server-owned identities and roles.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0056 Connect mobile sign-in to canonical backend identity](../tickets/AP-0056-verified-mobile-identity.md): Done; Java21 unit/PostgreSQL/full verification and coverage passed.
- [AP-0057 Support profile onboarding and language settings](../tickets/AP-0057-mobile-profile-onboarding.md): Done; Java21 unit/PostgreSQL/full verification passed.
- [AP-0058 Support seller store setup and public store views](../tickets/AP-0058-mobile-seller-store.md): In Progress; implementation and verification underway.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.

AP-0056 configuration/security and verification limits are recorded in [mobile authentication](../../docs/mobile-authentication.md). AP-0056 and AP-0057 are verified; F15 remains In Progress until AP-0058 is implemented and verified.
