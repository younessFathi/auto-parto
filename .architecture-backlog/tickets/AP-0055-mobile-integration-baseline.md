# AP-0055 Establish the integration baseline and reuse delivered work

- **Status:** Done
- **Type:** Technical Enhancement
- **Feature:** [F14 Mobile Contract Foundation](../features/F14-mobile-contract-foundation.md)
- **Linked Tickets:** None
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `backend git history and handover.md; cached github/main 2070093`; [initiative](../frontend-alignment/README.md).
- **Priority:** P0 — foundation
- **Implementation:** Baseline recorded and validated; isolated branch created from refreshed main. Direct single-agent delivery requested by user on 2026-12-11.

## Description

Identify a reproducible implementation base that includes delivered F13 and any subsequently approved integration dependencies. The current design branch must not be treated as the latest runtime.

## Dependencies and boundaries

No ticket prerequisites; AP-0054 and AP-0055 may be refined in parallel.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Refresh remote/base evidence when implementation starts; record backend and mobile SHAs and environment requirements without changing unrelated worktrees.
2. Confirm AP-0050 through AP-0053 behavior and completion evidence; reuse it instead of recreating funding authority, recipient permissions, acceptance transactions or preference enforcement.
3. Reconcile dependencies on AP-0025 error contracts, AP-0023 observability and AP-0048 OpenAPI using actual implementation evidence, not stale ticket labels.
4. Create an isolated implementation branch/worktree from the agreed base only when implementation is requested; preserve the current checkout and unrelated documentation.

## Test Scenarios

1. Given the older local branch and newer runtime work, when the base is selected, then its SHA and included fixes are explicit.
2. Given unrelated dirty files, when baseline setup is performed, then none are overwritten or committed.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.

## Completion evidence (2026-12-11)

- [Baseline report](../../docs/mobile-contract/baseline.md) and [pinned evidence](../../docs/mobile-contract/baseline.json) record successful main refresh, exact revisions, branch isolation, F13 reuse, separate AP-0025/AP-0023/AP-0048 work and Java/Docker/mobile requirements.
- Validator passed baseline ancestry, evidence hashes, separate-candidate inclusion and unchanged runtime paths, as well as the pinned mobile contract checks. Markdown links and whitespace passed.
- No Java/mobile runtime suites or fresh CI claimed for design-only work. Docker readiness is unverified and host Java is 23; later runtime verification requires the documented toolchain. No push, merge or deployment.
- AP-0054 committed separately as 8fe6841; this task is the following commit for human review.
