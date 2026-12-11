# AP-0054 Define the mobile workflow and policy contract

- **Status:** Done
- **Type:** Technical Enhancement
- **Feature:** [F14 Mobile Contract Foundation](../features/F14-mobile-contract-foundation.md)
- **Linked Tickets:** None
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `convex/schema.ts; convex/deals/update.ts; convex/walletLogic.ts; convex/requestTimeline.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P0 — foundation
- **Implementation:** Design completed; no application behavior changed. User requested direct single-agent delivery and commit-by-commit human review on 2026-12-11.

## Description

As the delivery team, define a shared backend/mobile contract so every existing screen has an explicit implementation target. This is design/refinement work; creating this backlog does not start runtime implementation.

## Dependencies and boundaries

No ticket prerequisites; AP-0054 and AP-0055 may be refined in parallel.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Inventory every active mobile query, mutation, action and route with actor, inputs, output, empty/loading/error behavior and an owning ticket; distinguish active calls from legacy REST/mock code.
2. Record identity/token verification choice, role assignment, suspension, account deletion and public-versus-private data policy. Target Java/PostgreSQL as the business source of truth; retaining Clerk as identity provider requires verified server-side mapping.
3. Define request, offer and fulfillment state machines with actor permissions, edit/cancel/delete/expiry rules, notification intents and retry behavior. A selected offer is not proof of completed fulfillment or payment.
4. Record commission 5%, minimum balance 20 MAD, maximum wallet/top-up semantics, welcome-credit entitlement, quota reset/consumption and rounding policy; validate observed frontend values rather than silently copying ambiguous rules.
5. Reconcile F13: preserve recipient decision authority, atomic competing-offer rejection and trusted funding; acceptance itself remains free of automatic wallet movement unless an explicit replacement decision is recorded. Document post-acceptance fulfillment separately from CLOSED/reserved allocation.
6. Publish OpenAPI/DTO mapping for UUIDs, exact minor-unit money, timestamps, cursors, error codes and expectedVersion; unresolved policy decisions remain explicit blockers for affected tickets.

## Test Scenarios

1. Given each active mobile screen, when the contract is reviewed, then every interaction maps to a ticket and response/error schema.
2. Given accepted versus completed or legacy versus mobile money semantics, when mapping is reviewed, then no contradictory state or implicit funds movement is accepted.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.

## Completion evidence (2026-12-11)

- [Contract artifacts](../../docs/mobile-contract/README.md): 55 active Convex operations, 34 route/layout modules, target OpenAPI/DTOs, actor/state matrices, exact money, quota/funding rules, UI errors and recovery.
- [Validator](../../scripts/check_mobile_contract.py) checks the pinned mobile source inventory, route coverage, schema references, security, fixtures and allocation/fulfillment/capture invariants.
- Decision register retains cap, quota-counting, promotional entitlement, expiry, channels and destructive-removal gates for dependent runtime work. Design completion does not approve those unresolved choices.
- Validation: `python3 scripts/check_mobile_contract.py --mobile-root /Users/yono/vpFinder-Mobile` passed; no Java/mobile runtime suite claimed for this design-only task. Specialist delegation waived by explicit user instruction; human commit review is next.
