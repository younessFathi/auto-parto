# F14 Mobile Contract Foundation

- **Status:** Done
- **Initiative:** [Frontend alignment](../frontend-alignment/README.md)
- **Scope authorization:** User requested this backlog on 2026-12-11. Runtime implementation has not been requested by this planning step.

## Goal and architecture

Establish the screen-by-screen contract, approved business transitions, and an implementation baseline that includes delivered marketplace fixes.
Use canonical server-derived identities, Java/WebFlux domain services, PostgreSQL transactions and existing durable delivery/storage boundaries. Redis remains bounded and recoverable. Exact contract decisions are owned by AP-0054; preserve delivered F13 guarantees.

## Tickets and order

- [AP-0054 Define the mobile workflow and policy contract](../tickets/AP-0054-mobile-workflow-contract.md): Done; design contract validated.
- [AP-0055 Establish the integration baseline and reuse delivered work](../tickets/AP-0055-mobile-integration-baseline.md): Done; integration baseline validated.

## Feature acceptance

Every linked ticket satisfies its criteria and verification, its mobile interactions are mapped in the initiative matrix, and dependent screens demonstrate consistent success, denial, failure and recovery behavior. Do not mark Done based only on endpoint existence. Dependencies, sequencing and release coupling are recorded in the [roadmap](../frontend-alignment/roadmap.md).

## Boundaries

No unrelated legacy ticket is reopened, no provider purchase or real financial action is authorized, and no code/rollout starts merely because this feature index exists. Full parity includes this feature unless the user explicitly changes scope.

F14 is a design/baseline feature: its scenario evidence is the contract and validated inventory; actual screen/runtime parity belongs to later features. User requested direct single-agent task commits on 2026-12-11; no specialist approval is claimed.

## Completion evidence (2026-12-11)

AP-0054/AP-0055 design and baseline are complete in separate task commits. See the [contract](../../docs/mobile-contract/README.md), [baseline](../../docs/mobile-contract/baseline.md) and [validator](../../scripts/check_mobile_contract.py). The 55 active operations and 34 route/layout modules are inventoried; unresolved later-policy gates remain explicit. Source/fixture/link/ancestry checks passed. No application or mobile runtime behavior changed; human commit review is pending, and specialist delegation was explicitly waived by the user.
