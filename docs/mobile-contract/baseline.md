# Integration baseline — AP-0055

Recorded 2026-12-11 after a successful `git fetch github main`. [Machine-readable evidence](baseline.json) pins full SHAs and source hashes. This is an integration planning baseline, not a fresh certification of runtime tests, security, CI or deployment.

## Selected revisions and isolation

| Component | Selected revision / action |
| --- | --- |
| Backend main | `207009345d13dc7048b7b7cb9788686458138fa8` — refreshed `github/main` and FETCH_HEAD matched |
| Backend tree | `2e03cec8b074d69bc207638a7cb9a6dd8ff57949` — identical to delivered F13 candidate tree |
| Mobile | `79b8e5e21a270057f0be81a9587eab858c532bbc` — source worktree clean; not modified |
| Feature branch | `codex/f14-mobile-contract-foundation`, created directly from refreshed GitHub main |
| Isolated checkout | `/private/tmp/auto-parto-f14-mobile-contract-20261211` |
| First task | AP-0054 contract commit `8fe6841`; AP-0055 is a separate following commit |
| Existing checkout | `/Users/yono/auto-parto` remains on its original design branch; its modified backlog README, ignored local plans and unrelated untracked architecture prompt document are preserved |

Local branch `main` was behind the remote main and was not used or moved. No unrelated worktree was rebased, reset or cleaned. No remote push, PR, CI run or deployment is part of this handoff. The feature branch initially tracks `github/main`; a later publication must explicitly select the feature refspec, never push to main.

## Reuse delivered F13 capabilities

| Task | Source evidence in selected main | Existing regression evidence to reuse/extend |
| --- | --- | --- |
| AP-0050 | [WalletFundingController](../../src/main/java/auto/parto/api/WalletFundingController.java), [WalletFundingService](../../src/main/java/auto/parto/service/WalletFundingService.java), [SellerController](../../src/main/java/auto/parto/api/SellerController.java): privileged confirmed funding; seller self-credit denied | [Funding integration tests](../../src/test/java/auto/parto/persistence/R2dbcWalletFundingRepositoryIT.java): globally unique references, concurrent claims, persisted admin status, replay, overflow/rollback; [HTTP tests](../../src/test/java/auto/parto/api/WalletFundingControllerTest.java) |
| AP-0051 | [PostgresqlOfferService](../../src/main/java/auto/parto/service/PostgresqlOfferService.java): request buyer/listing seller is decision recipient; unrelated actors/admin have no override | [Authority matrix](../../src/test/java/auto/parto/service/PostgresqlOfferServiceTest.java), [OfferControllerTest](../../src/test/java/auto/parto/api/OfferControllerTest.java) |
| AP-0052 | [R2dbcOfferRepository](../../src/main/java/auto/parto/persistence/R2dbcOfferRepository.java): target-first locking, CLOSED request/RESERVED listing, rejected competitors, immutable acceptance receipt and two notification intents; [OfferResponse](../../src/main/java/auto/parto/dto/OfferResponse.java) includes version/acceptance ID | [AtomicOfferAcceptanceIT](../../src/test/java/auto/parto/persistence/AtomicOfferAcceptanceIT.java): both origin journeys, no wallet movement, repeat/concurrent acceptance, rollback and recovery |
| AP-0053 | [NotificationPreferenceFilter](../../src/main/java/auto/parto/service/notification/NotificationPreferenceFilter.java) plus existing dispatch/replay boundaries enforce known channel/type decisions | [Filter tests](../../src/test/java/auto/parto/service/notification/NotificationPreferenceFilterTest.java), [Preferences service tests](../../src/test/java/auto/parto/service/NotificationPreferencesServiceTest.java), [repository integration tests](../../src/test/java/auto/parto/persistence/R2dbcNotificationPreferencesRepositoryIT.java) |

These source/test files exist and were inspected. They were not executed by this design-only feature. F13 is merged as PR25; its selected main tree equals candidate `2037a53`. The original checkout's immutable 2026-11-28 completion-evidence record reports historical approvals, 508 unit/186 integration tests and successful CI. That is historical provenance, not a claim of fresh passing suites here. Main's F13 ticket labels were stale; this feature neither reimplements the work nor rewrites that unrelated historical bookkeeping.

## Dependencies outside the selected main

| Work | Evidence / selected-base finding | Integration treatment |
| --- | --- | --- |
| AP-0025 | Shared ApiErrorResponse/envelope documentation already exists in main. Follow-up `49dbab3` and repair `f32ba19` are not ancestors of selected main | Preserve existing envelope fields now. Do not claim the later shared-error normalization/regression repair is included; reassess its delivery state before using new guarantees |
| AP-0023 | Handover describes ongoing observability work based on `f32ba19`; that base is not an ancestor of selected main. No complete later observability delivery is established by F14 | Use existing logging/health safely; do not assume durable trace propagation, collector or staging evidence is ready. Align request IDs without importing unfinished telemetry |
| AP-0048/AP-0049 | `docs/api-openapi-domain-design.md` exists in main; the later accepted-design/AP-0048 preparation candidate `fdc02f9` is not an ancestor of selected main | The AP-0054 OpenAPI file is standalone design, not a served domain group or admin token utility. Re-establish AP-0048 before depending on those runtime capabilities |
| Authentication | [Canonical authentication](../canonical-authentication.md) explicitly says email OTP is the only enabled credential flow; Google/Clerk are disabled | AP-0056 implements verified provider exchange; no partial config switch is treated as an existing integration |

An ancestor check proves inclusion or absence of that specific candidate, not whether equivalent work might exist elsewhere. AP-0055 records the inspected branch evidence; it does not cherry-pick, approve or close those other deliveries.

## Reproducible development requirements

Backend requires Java 21, Maven wrapper, application PostgreSQL, separate audit PostgreSQL, Redis and storage through the existing abstraction. Docker/Testcontainers is required for `./mvnw -B verify`. Use the repository [README](../../README.md), [development cutover guide](../postgresql-development-cutover.md) and safe `.env.example` variable names; never copy real credentials into this contract. Identity/push/storage credentials and the mobile device-reachable API base URL become required only for the corresponding live integration.

The host reports Java 23.0.1 as its only installed JVM. The Docker CLI is present, but the daemon version probe did not complete and was interrupted with exit 130; Docker readiness is not verified. No containers were started or changed. This does not block validation of the design artifacts, but a Java 21 toolchain and responsive Docker must be established before runtime ticket verification.

Mobile `package.json` has `dev`, `build:web`, `lint`, `android` and `ios` scripts. It has no configured unit/E2E script. Do not invent a passing mobile test suite or run dependency-changing tooling as part of baseline discovery. AP-0084 must establish appropriate type/lint/unit/device tooling under the mobile repository's rules.

CI in selected main triggers push builds for main/feat/fix/chore branches and PRs targeting main. The new `codex/` branch is not covered by that push filter; a future PR targeting main is needed for the existing PR trigger unless CI scope is explicitly changed later. No CI workflow change or publication is required for F14.

## Validation and next increment

`python3 scripts/check_mobile_contract.py --mobile-root /Users/yono/vpFinder-Mobile` validates pinned inventory, source arguments, call sites, routes, references, examples, security metadata and design invariants. Baseline checks also confirm the branch descends from selected main, source hashes match, runtime paths are unchanged and unrelated candidate ancestry is recorded accurately. Local Markdown links and `git diff --check` pass.

No Maven or mobile runtime suites ran because F14 changes only documentation and its validator. No independent coder/reviewer/DevOps approval was requested: the user explicitly waived delegation and requested direct task commits for human review.

F14 is complete when AP-0054/AP-0055 design evidence is committed separately. AP-0056 is the next runtime ticket, ready for refinement after human review of these commits; its first-login account-linking and suspension/session guarantees must be implemented and tested, not presumed. Financial/deletion/delivery-policy decisions remain explicit blockers for the affected later tickets.
