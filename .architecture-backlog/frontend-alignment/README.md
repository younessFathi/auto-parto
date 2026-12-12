# Frontend Alignment Backlog — vpFinder-Mobile

- **Created:** 2026-12-11
- **Mission:** Make the Java backend support the existing React Native user journeys, then connect the mobile client to it.
- **Authorization:** User explicitly requested a new backlog and feature/task creation. This delivery creates planning artifacts; no runtime implementation, repository cutover, real money operation or deployment has started.
- **Progress:** 10 features; 32 tasks; AP-0054–AP-0057 Done (4/32 tasks); runtime parity not implemented. AP-0058 is Ready; other tasks retain prerequisite/policy gates. F14 is Done; F15 is In Progress; other feature indexes remain Proposed.

## Architecture and scope

Java/WebFlux and PostgreSQL are the target authority for business data and lifecycle rules. The mobile UX is the functional reference. Convex currently supplies application logic, persistence and live queries; replacing its URL does not integrate the applications. Clerk may remain the identity provider only through an explicitly verified server integration. Keep existing canonical identities, minor-unit money, authorization, durable outbox, bounded Redis and FileStorage/SeaweedFS boundaries.

The initiative covers sign-in/onboarding, profiles/stores, buyer requests, seller discovery, rich offers, decisions, dual confirmation, wallet reservations/commission, funding, media, inbox/push, chat, reviews, support, settings, tracking/history, mobile transport and end-to-end verification. Feature numbering continues at F14; task IDs AP-0054–AP-0085 are permanently reserved and must not be reused. Existing AP-0001–AP-0053 are references rather than duplicates.

Mobile backend replacement requires mobile source changes as well as Java capabilities. Those changes belong to `vpFinder-Mobile`, under its own repository rules and implementation permissions; no sibling files were edited by this planning task. Backoffice/admin-panel redesign is outside this mobile initiative; only minimal protected operator APIs required for funding, token issuance and support are included. Shipping providers, card processing, payouts/refunds and production infrastructure expansion are not inferred from UI labels.

## Evidence and baseline

- Mobile inspected at `79b8e5e` in the sibling `vpFinder-Mobile` repository.
- Current backend checkout: `feat/ap-0049-domain-openapi-design`, `0ce01e0`.
- Cached `github/main`: `2070093`; it already contains recipient decision authority, atomic acceptance/competitor rejection, offer versions and trusted admin funding. Remote freshness was not checked during planning.
- Local handover records F13 completion and newer error/observability work in other branches/worktrees. AP-0055 must re-establish the actual integration base and evidence before implementation.
- Earlier F13 decision: acceptance closes/reserves allocation and emits notifications without automatic wallet movement. Full mobile fulfillment and commission require explicitly documented extensions; do not erase F13 guarantees or equate allocation close with receipt/payment.

## Features

| Feature | Task range | Tasks |
| --- | --- | ---: |
| [F14 Mobile Contract Foundation](../features/F14-mobile-contract-foundation.md) | AP-0054–AP-0055 | 2 |
| [F15 Mobile Identity and Onboarding](../features/F15-mobile-identity-and-onboarding.md) | AP-0056–AP-0058 | 3 |
| [F16 Mobile Request Workflows](../features/F16-mobile-request-workflows.md) | AP-0059–AP-0061 | 3 |
| [F17 Mobile Offers and Fulfillment](../features/F17-mobile-offers-and-fulfillment.md) | AP-0062–AP-0065 | 4 |
| [F18 Mobile Wallet and Commission](../features/F18-mobile-wallet-and-commission.md) | AP-0066–AP-0070 | 5 |
| [F19 Mobile Media](../features/F19-mobile-media.md) | AP-0071–AP-0072 | 2 |
| [F20 Mobile Notifications](../features/F20-mobile-notifications.md) | AP-0073–AP-0075 | 3 |
| [F21 Mobile Conversations](../features/F21-mobile-conversations.md) | AP-0076–AP-0077 | 2 |
| [F22 Mobile Reviews, Support and Privacy](../features/F22-mobile-reviews-support-and-privacy.md) | AP-0078–AP-0080 | 3 |
| [F23 Mobile Integration and Release](../features/F23-mobile-integration-and-release.md) | AP-0081–AP-0085 | 5 |

## Planning documents

- [Screen and workflow coverage matrix](contract-matrix.md)
- [Decisions and safeguards](decisions.md)
- [Dependency order, milestones and task registry](roadmap.md)
- [Parent architecture backlog](../README.md)

## Delivery rules and completion

Implement one ticket at a time after the contract and base are established. Follow the project coder/reviewer/DevOps workflow for implementation, with focused tests, exact-candidate reviews and normal publication/CI gates. Every task retains explicit acceptance criteria, failure/security/recovery scenarios and prerequisites. Cross-feature invariants must be enabled together: request quotas with request creation; offer holds with offer creation/editing; hold release with rejection/cancellation; capture with final dual confirmation.

Full alignment is complete only when all 32 tasks meet their criteria, every active in-scope mobile call has moved to Java, Convex business writes are disabled, and the pinned client/backend pair passes automated success, authorization, money, concurrency, failure and reconnect/restart scenarios. A visible screen or existing endpoint alone is insufficient. An intentionally deferred workflow needs an explicit scope decision and cannot silently count as parity.

This backlog is the repository-local plan. No GitHub issues, implementation approvals, successful tests, PRs or deployments are implied by its creation.

F14 execution began on 2026-12-11 at the user's request, with one direct-agent commit per task and no coder/reviewer/DevOps delegation. See the [AP-0054 contract](../../docs/mobile-contract/README.md).

F14 is complete as a design/baseline feature. [Baseline evidence](../../docs/mobile-contract/baseline.md) identifies the exact integration base and unmerged dependencies. The two F14 commits await the user's review; no later runtime feature has started.

AP-0056 now supplies opt-in exchange/bootstrap implementations. Its ticket and pinned evidence record passing Java21 unit/integration/coverage verification. Mobile cutover and later onboarding/store tasks are not implemented by this increment.

AP-0057 profile/language persistence and onboarding are verified. See [profile details](../../docs/mobile-profile-onboarding.md) and [evidence](../../docs/mobile-contract/ap0057-verification.json). Seller completion still requires AP-0058; media upload and client cutover remain later tasks.
