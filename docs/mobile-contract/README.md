# Mobile workflow contract — AP-0054

**Design delivery, 2026-12-11.** This is a target contract, not an implemented API. The Java backend remains unchanged. Source evidence is pinned in [operations.json](operations.json) and [routes.json](routes.json); the implementation base is established separately by AP-0055. The owner requested direct single-agent work and a separate reviewable commit for each F14 task; no independent specialist approval is claimed.

## Artifacts and completeness

- [Operation inventory](operations.json): all 55 active Convex operations, their 78 active call sites, observed input declarations, target method/path/body/response, actor, owning ticket and loading/empty/error behavior. Two extra references belong to the unimported `useProfileImageSync` hook and are explicitly excluded.
- [Route inventory](routes.json): all 34 Expo route/layout modules, including wrappers, redirects and screens with no remote operations. Authentication callbacks/sign-out, local settings and upload HTTP are covered below rather than misclassified as Convex calls.
- [OpenAPI 3.1 contract](openapi.json): 57 HTTP operations (including the opt-in AP-0058 store routes; accept/reject share one status operation; provider exchange is additional) and concrete request/response schemas. This standalone document is not served by Spring or claimed to match live Swagger.
- [Workflow and policy contract](workflows.md): identity, roles, state transitions, side effects, exact money, quotas, notifications, retention and recovery.
- [DTO mapping and UI behavior](mapping.md): source-to-target field conversion, visibility, errors and non-Convex interactions.
- [Integration baseline](baseline.md): refreshed main/mobile revisions, reusable F13 capabilities, unmerged dependencies and runtime verification prerequisites.
- [Decision register](../../.architecture-backlog/frontend-alignment/decisions.md): recommendations and unresolved product choices with blocked implementation owners.

The proposed `/api/v1/mobile` namespace is an additive client facade: projections compose the existing domain services, and commands delegate to the same transaction/ownership rules. It does not create a second offer, wallet or identity implementation. Existing `/api/v1/part-requests`, offers, listing, wallet and notification APIs remain compatible. The facade makes the target explicit without falsely presenting today's DTOs as mobile-ready. Names are now specified for implementation; later changes require updating this contract and its consumer tests together.

## Contract conventions

All ordinary operations require the existing canonical application JWT. The exception is `/auth/mobile/exchange`, which verifies a dedicated Clerk credential and issues that canonical token. All actors are derived server-side. UUID path IDs identify resources, never trusted acting-user identities. Additional schemas reject unknown writable properties.

Pages are `{items, nextCursor}` (default limit 20, maximum 100). An exhausted cursor is null; an empty page is successful, not 404. Notification pages also include authoritative `unreadCount`; badges must not count a truncated page. Timestamps use UTC RFC3339 instants; source epoch milliseconds are converted at the adapter. Query loading is distinct from empty and unauthorized states.

Financial amounts use `{amountMinor: "10000", currency: "MAD"}` in this mobile facade. Decimal strings preserve signed-int64 accuracy across JavaScript and Java; existing canonical numeric APIs are not changed. Versions are nonnegative safe JSON integers. Mutating retries reuse an `Idempotency-Key`; entity changes also require `expectedVersion` where specified. Creation does not require a version. Reads never create a wallet credit, conversation or offer as a side effect.

The `Money` schema is unsigned for these display/command amounts; ledger direction is a separate field. Server validation also caps the parsed integer at `9223372036854775807`, and every arithmetic operation is overflow-safe. No money conversion through `double`, `float` or JavaScript `Number` arithmetic is allowed. Latitude, longitude and rating averages are not monetary fields.

## Scope and decision status

AP-0054 delivers a complete design and explicitly records unresolved decisions, as its acceptance criteria allow. It does not assert user approval of every proposed policy. Identity integration technique and safe API conventions are technical design choices; financial caps, token policy extensions, automatic expiry and destructive removal choices remain gated in the decision register. Dependent runtime tickets remain Blocked until their prerequisites and relevant decisions are satisfied. The initial backlog is included in this commit because its new files were previously ignored/local and would otherwise be absent from a fresh checkout.

Run `python3 scripts/check_mobile_contract.py` for self-contained structural/semantic checks. Add `--mobile-root /path/to/vpFinder-Mobile` to verify the pinned source SHA, active calls, source evidence and route inventory against the clone. These are documentation-contract checks, not Maven, device or endpoint tests.

## AP-0056 implementation update

The optional verified exchange and GET `/api/v1/mobile/me` bootstrap now have backend implementations, disabled by default. See [runtime configuration and security](../mobile-authentication.md). Other operations remain targets. Display-name/language persistence and onboarding writes belong to AP-0057. The design validator checks F14's historical runtime scope at its pinned commit rather than incorrectly forbidding all later runtime work.

AP-0056 verification is complete under Java21/Docker, including4identity PostgreSQL cases,542unit/190integration tests and all coverage gates. See [pinned evidence](ap0056-verification.json). Its two opt-in endpoints are verified backend implementations; remaining workflows are still targets.

## AP-0057 implementation update

GET `/api/v1/mobile/me` now returns persisted private profile fields and onboarding progress. PATCH profile/language support validated, versioned, idempotent owned updates. See [contract](../mobile-profile-onboarding.md) and [passing Java21/Docker evidence](ap0057-verification.json). Remaining store/upload/client workflows are still separate.

## AP-0058 implementation update

`GET` and `PATCH /api/v1/mobile/me/store` and authenticated `GET /api/v1/mobile/stores/{sellerPublicId}` now have opt-in backend implementations. The PATCH contract uses a version and idempotency key; public responses include stable null rating and offer-summary placeholders. See [seller store behavior](../mobile-seller-store.md). Null optional StoreWrite fields are treated as omitted; explicit clear flags apply where supported. Mobile seller sessions are forbidden from creating offers through the legacy offer endpoints until AP-0066–AP-0068 complete the required financial and availability gates. AP-0071 still owns the media upload lifecycle.
