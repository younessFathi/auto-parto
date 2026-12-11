# Frontend alignment — delivery roadmap

## Milestones

1. **M0: contract and baseline** — AP-0054/AP-0055. Confirm current source, states, policy choices, operation inventory and implementation branch. AP-0054 and AP-0055 are Done; F14 contract/baseline delivery is complete.
2. **M1: identity, profiles and media foundation** — AP-0056–AP-0058, AP-0071/AP-0072 and AP-0081 after their prerequisites. Prove Google sign-in, canonical bootstrap and owned storage before wiring screens.
3. **M2: financial prerequisites** — AP-0066–AP-0068. Define holds, exact settlement hooks and quotas before enabling request/offer write paths that consume them. AP-0069/AP-0070 complete the funding journeys when media/identity are available.
4. **M3: core marketplace journey** — AP-0059–AP-0065 with shared reservation/settlement hooks. Prove two sellers competing, buyer acceptance and both confirmations; cancellation/rejection must release holds consistently.
5. **M4: supporting mobile workflows** — AP-0073–AP-0080 after recorded dependencies. Add inbox/push/preferences, participant chat/read state, reviews, support and actionable account settings.
6. **M5: client cutover and parity** — AP-0083 live reconciliation, AP-0082 full active-call migration, AP-0084 exact-candidate end-to-end proof, then AP-0085 operational handoff. M5 remains incomplete while any in-scope screen still writes Convex business data.

Milestones describe outcomes rather than overriding task dependencies. Independent tasks may be refined in parallel, but implementation follows the project ticket-by-ticket delivery gates. Financial/shared-state integrations must land as safe increments and cannot leave affected public writes partially enabled.

## One valid dependency-respecting order

AP-0054 → AP-0055 → AP-0056 → AP-0066 → AP-0057 → AP-0067 → AP-0068 → AP-0070 → AP-0071 → AP-0073 → AP-0079 → AP-0081 → AP-0058 → AP-0059 → AP-0069 → AP-0072 → AP-0075 → AP-0080 → AP-0060 → AP-0061 → AP-0062 → AP-0074 → AP-0063 → AP-0076 → AP-0064 → AP-0077 → AP-0065 → AP-0078 → AP-0083 → AP-0082 → AP-0084 → AP-0085

This is an ordering example, not an instruction to batch all tickets into one change. AP-0083 precedes AP-0082 because replacing the active calls must preserve live refresh behavior. Funding is separately tracked from commission capture; no card gateway or purchase-price processing is introduced.

## Task registry

| Task | Initial state | Prerequisites |
| --- | --- | --- |
| [AP-0054 Define the mobile workflow and policy contract](../tickets/AP-0054-mobile-workflow-contract.md) | Done | None |
| [AP-0055 Establish the integration baseline and reuse delivered work](../tickets/AP-0055-mobile-integration-baseline.md) | Done | None |
| [AP-0056 Connect mobile sign-in to canonical backend identity](../tickets/AP-0056-verified-mobile-identity.md) | In Progress | AP-0054, AP-0055 |
| [AP-0057 Support profile onboarding and language settings](../tickets/AP-0057-mobile-profile-onboarding.md) | Blocked | AP-0056 |
| [AP-0058 Support seller store setup and public store views](../tickets/AP-0058-mobile-seller-store.md) | Blocked | AP-0057 |
| [AP-0059 Align request creation, detail and editing](../tickets/AP-0059-mobile-request-authoring.md) | Blocked | AP-0054, AP-0056, AP-0068, AP-0071 |
| [AP-0060 Provide seller request discovery and screen projections](../tickets/AP-0060-mobile-request-discovery.md) | Blocked | AP-0059 |
| [AP-0061 Make request cancellation and removal consistent](../tickets/AP-0061-mobile-request-cancellation-removal.md) | Blocked | AP-0059, AP-0067 |
| [AP-0062 Support rich offer creation, editing and lists](../tickets/AP-0062-mobile-rich-offers.md) | Blocked | AP-0054, AP-0056, AP-0059, AP-0066, AP-0068, AP-0071 |
| [AP-0063 Align buyer decisions and competing-offer outcomes](../tickets/AP-0063-mobile-offer-decisions.md) | Blocked | AP-0055, AP-0062, AP-0067 |
| [AP-0064 Implement buyer and seller fulfillment confirmation](../tickets/AP-0064-mobile-dual-confirmation.md) | Blocked | AP-0063, AP-0067 |
| [AP-0065 Provide truthful tracking, history and dashboard counts](../tickets/AP-0065-mobile-tracking-history.md) | Blocked | AP-0060, AP-0062, AP-0064 |
| [AP-0066 Reserve and adjust seller commission safely](../tickets/AP-0066-mobile-commission-reservations.md) | Blocked | AP-0054, AP-0055; D05 cap policy |
| [AP-0067 Release and capture commission through lifecycle events](../tickets/AP-0067-mobile-commission-settlement.md) | Blocked | AP-0066 |
| [AP-0068 Implement welcome credit and daily activity limits](../tickets/AP-0068-mobile-credits-and-quotas.md) | Blocked | AP-0054, AP-0056, AP-0066 |
| [AP-0069 Support bank/manual top-up submission and status](../tickets/AP-0069-mobile-bank-topups.md) | Blocked | AP-0055, AP-0056, AP-0066, AP-0071 |
| [AP-0070 Support administrator-issued recharge tokens](../tickets/AP-0070-mobile-recharge-tokens.md) | Blocked | AP-0055, AP-0056, AP-0066 |
| [AP-0071 Extend owned media uploads for all mobile entities](../tickets/AP-0071-mobile-owned-media-uploads.md) | Blocked | AP-0054, AP-0056 |
| [AP-0072 Provide mobile-compatible media retrieval and cleanup](../tickets/AP-0072-mobile-media-delivery.md) | Blocked | AP-0071 |
| [AP-0073 Provide persistent notification inbox and read state](../tickets/AP-0073-mobile-notification-inbox.md) | Blocked | AP-0054, AP-0056 |
| [AP-0074 Deliver compatible mobile push and deep links](../tickets/AP-0074-mobile-expo-push.md) | Blocked | AP-0056, AP-0073, AP-0075 |
| [AP-0075 Map mobile notification categories and language](../tickets/AP-0075-mobile-notification-preferences.md) | Blocked | AP-0054, AP-0057, AP-0073 |
| [AP-0076 Provide participant-only deal conversations and messages](../tickets/AP-0076-mobile-private-chat.md) | Blocked | AP-0054, AP-0056, AP-0062 |
| [AP-0077 Support chat read cursors and live updates](../tickets/AP-0077-mobile-chat-unread-events.md) | Blocked | AP-0076, AP-0073 |
| [AP-0078 Provide completed-deal reviews and store ratings](../tickets/AP-0078-mobile-reviews-ratings.md) | Blocked | AP-0058, AP-0064 |
| [AP-0079 Support the mobile help and contact workflow](../tickets/AP-0079-mobile-help-support.md) | Blocked | AP-0056 |
| [AP-0080 Align settings, suspension and account privacy behavior](../tickets/AP-0080-mobile-account-security-privacy.md) | Blocked | AP-0054, AP-0057 |
| [AP-0081 Build the typed mobile Java API client](../tickets/AP-0081-mobile-api-client-foundation.md) | Blocked | AP-0054, AP-0056 |
| [AP-0082 Replace active mobile business calls with Java APIs](../tickets/AP-0082-mobile-convex-cutover.md) | Blocked | AP-0057, AP-0058, AP-0060, AP-0061, AP-0063, AP-0064, AP-0065, AP-0067, AP-0068, AP-0069, AP-0070, AP-0072, AP-0074, AP-0075, AP-0077, AP-0078, AP-0079, AP-0080, AP-0081, AP-0083 |
| [AP-0083 Replace Convex live queries with bounded reconciliation](../tickets/AP-0083-mobile-realtime-reconciliation.md) | Blocked | AP-0065, AP-0073, AP-0077, AP-0081 |
| [AP-0084 Verify complete mobile/backend workflow parity](../tickets/AP-0084-mobile-end-to-end-parity.md) | Blocked | AP-0082, AP-0083 |
| [AP-0085 Prepare the tested integration and developer handoff](../tickets/AP-0085-mobile-integration-operational-handoff.md) | Blocked | AP-0084 |

## Required verification by increment

- Contract/baseline planning: validate internal links, unique IDs, source evidence, complete screen mapping, explicit policy decisions and an acyclic dependency graph.
- Behavior: focused unit tests and controller/security tests for success, validation, missing data, role and ownership denial and dependency failures.
- Durable/concurrent behavior: PostgreSQL/Redis/storage integration tests for atomicity, duplicate requests, competing transitions, retry exhaustion, restart and multi-instance behavior as relevant.
- Backend delivery: `./mvnw -B test`, then `./mvnw -B verify` with Docker, following exact-candidate review rules. Report missing Docker or skipped checks honestly.
- Mobile delivery: discover actual scripts/tooling from its package and contribution guide, then run applicable type/lint/unit and device/emulator E2E checks with backend contract fixtures. Do not invent a passing test command.
- Full parity: record the exact backend/client SHAs, environment and test evidence. Cover financial effects and counts as well as screen navigation; deep links, background/foreground and reconnect must preserve ownership and state.

## Reuse, decision and release gates

Existing completed architecture/F13 capabilities are dependencies, not new implementation tasks. Resolve baseline differences through AP-0055 before selecting fixes. AP-0054 owns unresolved semantics from the decision register; unresolved decisions keep dependent runtime work blocked. A ticket cannot be Done with unverified acceptance criteria, and no smaller UI demo closes this whole initiative.

No calendar estimates or delivery promises are inferred from source inspection. Estimate each increment after contract refinement and baseline verification. This plan does not publish GitHub issues, merge code, provision accounts or deploy production.
