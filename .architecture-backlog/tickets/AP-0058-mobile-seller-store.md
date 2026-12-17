# AP-0058 Support seller store setup and public store views

- **Status:** In Progress
- **Type:** User Story
- **Feature:** [F15 Mobile Identity and Onboarding](../features/F15-mobile-identity-and-onboarding.md)
- **Linked Tickets:** [AP-0057](AP-0057-mobile-profile-onboarding.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/(auth)/complete-account.tsx; app/(tabs)/store.tsx; convex/users.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Backend implementation and verification are complete on `codex/ap-0058-mobile-seller-store`; awaiting the user's commit-by-commit review. The feature remains opt-in and the mobile repository was not modified. Review corrections gate mobile seller offer creation on both legacy aliases and align nullable StoreWrite fields with the runtime. A PostgreSQL and WebFlux regression now covers seller onboarding with an unavailable store, canonical session refresh and denial through both offer aliases.

## Description

As a seller, configure my store; as a buyer, inspect its public details and availability.

## Dependencies and boundaries

AP-0057 is complete. Reuse profile step/store step flags, audited owner-row updates and canonical role refresh; do not mark seller onboarding complete without validated store data.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Persist and validate store name, address, coordinates, place reference, thumbnail reference and availability; coordinate ranges and text lengths are bounded.
2. Expose separate owned-edit and public-read DTOs with placeholders for rating aggregates and seller offer summaries supplied by their owning tickets.
3. Only the owning seller may change store information; suspended or incomplete sellers follow the contract when publishing offers.
4. Persist store completion and availability without granting admin privileges or exposing wallet/private account data.

## Test Scenarios

1. Given a valid seller store, when saved and reopened, then details and availability persist.
2. Given a buyer, another seller, invalid coordinates or private-field request, when editing/reading, then permissions and public-field boundaries hold.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
