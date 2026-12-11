# AP-0080 Align settings, suspension and account privacy behavior

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F22 Mobile Reviews, Support and Privacy](../features/F22-mobile-reviews-support-and-privacy.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0057](AP-0057-mobile-profile-onboarding.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/privacy-security/index.tsx; app/Settings/index.tsx; convex/userGuards.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a user, understand and use the account-security/settings actions actually exposed by the app.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Inventory actionable settings versus informational/external links; supply a backend contract for each actionable item and label unsupported controls explicitly.
2. Enforce suspension consistently across protected mutations and bootstrap without trusting cached client roles or flags.
3. Implement only the AP-0054 agreed account removal/export/security actions; preserve financial/audit retention, active commitments and required identity-provider coordination.
4. Use durable, idempotent cleanup/anonymization where required and revoke device access appropriately; do not erase ledger history or expose private data in exports.

## Test Scenarios

1. Given each actionable setting, when used, then it has an implemented outcome or an explicit agreed unavailable state.
2. Given a suspended user, repeated removal or active financial commitments, when actions run, then security and retention rules hold without partial deletion.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
