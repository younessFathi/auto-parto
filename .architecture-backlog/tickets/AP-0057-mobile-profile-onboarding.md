# AP-0057 Support profile onboarding and language settings

- **Status:** Done
- **Type:** User Story
- **Feature:** [F15 Mobile Identity and Onboarding](../features/F15-mobile-identity-and-onboarding.md)
- **Linked Tickets:** [AP-0056](AP-0056-verified-mobile-identity.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `app/(auth)/complete-account.tsx; app/(tabs)/profile.tsx; convex/users.ts`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Backend profile/language increment implemented; Java 21/Docker full verification passed. User explicitly waived specialists and requested a separate commit.

## Description

As a signed-in user, complete and maintain my profile and preferred language without relying on Clerk metadata as business authority.

## Dependencies and boundaries

AP-0056 is implemented and verified under Java 21/Docker. This backend increment is implemented and verified; client cutover and store/media upload remain separately tracked.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Provide owned current-profile read/update with fullname, phone, avatar reference, preferred language en/fr/ar and explicit onboarding progress.
2. Validate required role-specific fields before completing onboarding; retries and partial onboarding resume without losing saved data.
3. Return server-authoritative role, suspension and completion flags for routing; sensitive fields cannot be patched by ordinary profile updates.
4. Prevent private profile fields from leaking into public store/request summaries and document phone/locale validation.

## Test Scenarios

1. Given an interrupted onboarding, when the user resumes, then saved fields and remaining steps are returned.
2. Given another user ID, forbidden role fields or unsupported locale, when submitted, then the update is rejected without changing the profile.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.

## Completion evidence (2026-12-12)

- [Profile contract/configuration](../../docs/mobile-profile-onboarding.md): owned persisted name/phone/avatar reference/locale; strict fields/types; versioned idempotent writes and explicit server progress. Role remains UNASSIGNED in drafts; one-time assignment on profile completion; seller remains incomplete until AP-0058 store validation. Phone optional as in current UI, supplied phone normalized/validated as international E.164.
- V18 audited private profile columns, dedicated avatar ownership/purpose FK, completion constraints and unchanged legacy target/index checks. New avatar upload/finalization remains AP-0071; no unsafe URL shortcut. Existing public DTOs are unchanged and do not receive private profile fields.
- Concurrent/conflicting/scoped/expired key cases, reload/resume, actor audit, rollback after response-write failure, strict HTTP input, stale-token roles, dedicated avatar status/purpose/owner and suspension paths covered.
- Java 21 `./mvnw -B clean test`: 553 tests, 0 failures/errors, 1 pre-existing skip. Final `./mvnw -B clean verify`: 553 unit + 200 integration tests, 0 failures/errors, 1 pre-existing skip per suite; packaging and unchanged coverage gates passed. All 10 new profile PostgreSQL cases passed.
- [Pinned evidence](../../docs/mobile-contract/ap0057-verification.json), log `/private/tmp/ap0057-verify.log`; no AP-0057 scenario skipped. Existing disabled JWT placeholder context case remains unchanged.
- Explicit user waiver: no coder/reviewer/DevOps. One task commit for human review; no push, tenant configuration, frontend change or deployment. AP-0058 Ready; F15 remains In Progress.
