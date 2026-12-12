# Mobile profile onboarding — AP-0057

This opt-in backend increment extends AP-0056's canonical mobile identity. It does not modify the mobile clone, enable a tenant, create store data, credit a wallet or publish a public profile API. The same `auth.mobile.enabled` configuration controls it.

## Owned API

- GET `/api/v1/mobile/me`: persisted display name/fullname, optional normalized phone, locale en/fr/ar, safe active avatar metadata, version, role, suspension/completion flags and explicit `onboarding` progress.
- PATCH `/api/v1/mobile/me/profile`: optional displayName, phoneNumber, onboardingRole, completeOnboarding, avatarFilePublicId and clearAvatar, plus required expectedVersion.
- PATCH `/api/v1/mobile/me/language`: language en/fr/ar and required expectedVersion.

Both writes require an `Idempotency-Key` of 1..255 nonblank characters and the existing canonical mobile JWT. No acting-user ID is accepted in the body; `/me` always derives identity from the verified principal. Unknown fields, nonmatching scalar JSON types, malformed UUIDs, unsupported locales and forbidden role/status/completion fields are rejected. Validation and decoding are local to these DTOs; existing API mapper settings are unchanged.

A missing or null profile field preserves the saved value. Empty phone clears it; `clearAvatar=true` clears an avatar and cannot be combined with a new reference. Empty display name is allowed in a draft, but completing a profile requires a nonblank trimmed name, up to255 characters without embedded control characters. A completed profile cannot be made invalid by a later edit. Phone is optional as in the current mobile form. When supplied, strip spaces, parentheses and hyphens, then require international E.164-style `+` followed by2..15 digits, first digit nonzero. No country or leading-zero conversion is guessed; local-format numbers need an explicit country prefix.

## Server-owned progress and roles

Drafts retain UNASSIGNED authority while remembering the selected BUYER/SELLER role. `completeOnboarding=true` completes the **profile step**, after validating its fields and selected role. The server then assigns that role once; ordinary updates cannot change it. Client `role`, `onboardingCompleted`, `storeCompleted`, status, suspension, provider IDs and email are not writable profile fields.

- Draft -> `requiredSteps=["PROFILE"]`, overall completion false.
- Completed buyer profile -> BUYER, completion true, no required steps.
- Completed seller profile -> SELLER, `requiredSteps=["STORE"]`, overall completion false until AP-0058 validates/persists the store step. Repeating profile completion cannot bypass it.

The response contains `onboarding.selectedRole`, profileCompleted, storeCompleted and requiredSteps. After a role-changing response, exchange the provider session again before making another protected request: AP-0056 deliberately rejects a token whose role no longer matches persisted authority. If the first response is lost, re-exchange, then retry with the original key and payload. Reads/exchange return the saved profile and progress; Clerk metadata does not control routing or permission.

Mobile profile values are stored in explicit private app_users columns. Existing OTP profile DTOs/first-name/last-name contracts remain separate and unchanged; mobile displayName is not split or silently truncated to fit them. New fields are exposed only through authenticated `/me` projections; existing public/store/request DTOs are not expanded to include phone, provider association or internal IDs. `toString` for private profile data is redacted.

## Transactions, replay and failure

Updates lock the canonical user's row, recheck persisted status and token role, enforce the supplied version and commit profile changes, a minimal actor-linked audit record and the idempotent response in one PostgreSQL transaction. Pending/replayed keys are scoped to owner and operation. Replays of the same validated typed payload return the original response/version without a second mutation; changed payloads, stale versions and conflicting keys return 409. Clients refetch after conflicts, and after replay if they need changes made by later requests.

Replay snapshots are private database data; no public key-lookup endpoint exists. Retention follows a seven-day window. An expired key may be reused only as a new request with the current version; it cannot replay an old mutation with an old version. Failures before commit roll back the mutation/audit/key together. If the response is lost after commit, the same key recovers the committed response. Suspended users cannot mutate or replay writes; they can still read their own bootstrap under AP-0056. Provider/database failures fail closed with safe 503 envelopes and bounded timeouts. There are no new background queues or funds movements.

## Avatar boundary

AP-0057 accepts only an owned, ACTIVE JPEG/PNG/WebP file registered to the dedicated avatar target. Request/listing images, another user's files, pending/tombstoned files and raw URLs cannot be used. V18 extends the existing exactly-one-target rule with `avatar_owner_user_id`; its owner check and composite profile FK enforce avatar purpose and ownership at the database boundary too. Existing marketplace file targets/ownership constraints remain intact.

An active avatar response contains only public UUID, AVATAR purpose, ACTIVE state and content type, never an object key, path or proof URL. Invalidated/tombstoned avatars disappear from bootstrap reads. Creating/uploading/finalizing new avatar assets remains AP-0071, and renderable delivery/access URLs remain AP-0072; no upload shortcut or Cloudinary trust is introduced here. Existing file activation/audit/storage boundaries are reused.

## Verification

The ticket records actual results. Focused tests cover role/progress rules, strict HTTP decoding, owner-derived routing, optimistic races, identical/conflicting/scoped retries, restart/resume, seven-day key behavior, audit/response rollback, dedicated avatar constraints and suspension. Full verification uses Java 21, Docker and the existing unchanged coverage gates. No real tenant credentials or device cutover are presumed by test fixtures.

Completed verification: 553 unit / 200 integration tests, zero failures/errors, one pre-existing skip per suite; packaging and coverage passed. All 10 profile PostgreSQL cases passed. See [pinned evidence](mobile-contract/ap0057-verification.json).
