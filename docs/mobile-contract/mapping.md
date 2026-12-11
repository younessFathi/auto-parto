# DTO mapping and mobile behavior

The operation inventory contains each active call, observed input declaration, actor, owning task and exact target request/response schema reference. This document supplies field adapters and shared UI behavior. The schemas are design targets in an additive facade; do not reinterpret current canonical DTOs as already implementing them.

| Source mobile/Convex fields | Target contract | Adapter / visibility rule |
| --- | --- | --- |
| `_id`, id, requestId, dealId, sellerId | publicId, requestPublicId, offerPublicId, sellerPublicId | Canonical UUIDs, never reuse Convex IDs or internal database IDs. Path IDs select resources; acting identity is derived |
| clerkId/userId used as caller | `/me` bootstrap and canonical principal | Remove caller IDs from bodies; verified provider subject is mapped once on server |
| fullname, phoneNumber, image, preferredLanguage | Profile displayName, phoneNumber, avatar, preferredLanguage | Owned profile; public summaries exclude email/phone/provider subject |
| type, isProfileCompleted, onboarding metadata | Server role/onboardingCompleted/suspended | Only initial BUYER/SELLER selection; no role/admin patch through profile |
| storeName, storeAddress, storeLatitude/Longitude/PlaceId, storeThumbnail, isStoreAvailable | Store name/address/latitude/longitude/placeReference/thumbnail/available | Owned edit; published address/coordinates are intentional public marketplace fields |
| partName, nested vehicle, isNew/acceptsUsed | Request name, Vehicle, conditionIntent | true/true -> NEW_OR_USED; true/false -> NEW; false -> USED. Support all vehicle+condition combinations without requiring invisible category input |
| views_count, thumbnails, sellerDeal, trackedDealId | viewsCount, images, sellerOfferPublicId, selectedOfferPublicId | Actor-specific bounded projections; resolve the current seller's offer without exposing competitors |
| request/offer status | allocationStatus, decisionStatus, fulfillmentStatus, displayStatus | See workflows.md; selected/accepted is not completed |
| price/originalPrice/commissionMad/balanceMad/frozenMad | Money price/originalPrice/commission; Wallet balance/reserved/available | Decimal major units -> exact decimal minor-unit strings, currency MAD. 100 MAD -> "10000". No Number-based multiplication |
| Free Delivery / Pickup Only / Next Day Delivery | FREE_DELIVERY / PICKUP_ONLY / NEXT_DAY_DELIVERY | Enumerated adapter; estimates are seller claims, not delivery events |
| specifications | Specifications named bounded strings | Preserve visible keys; reject unbounded arbitrary maps |
| imageUrl/storageId/keepImageUrls/newImageUrls | owned filePublicId/filePublicIds | Upload, validate, finalize then attach; edits specify retained/new owned IDs, never authorize by matching URL strings |
| epoch milliseconds, ISO dates | UTC RFC3339 createdAt/updatedAt/confirmation timestamps | Source UI vehicle.year string becomes schema integer. Format locale on device only |
| implicit Convex optimistic state | expectedVersion plus idempotency key | State updates refetch on 409; retries reuse key. No fixed zero version after bootstrap |
| query `.collect()` arrays/paginationOpts | items/nextCursor/limit | Cursor opaque and actor/filter-bound; empty items is valid. No all-row fallback |
| listForUser unread slice length | NotificationPage.unreadCount | Server-authoritative total independent of page limit |
| token string on user | owned device provider/installation/platform/token | Multiple installations; no caller-controlled owner ID; unregister current installation on sign-out |
| chat text/read state | MessageWrite clientMessagePublicId, ReadWrite throughMessagePublicId | Stable idempotent send; only move read cursor through an observed message |
| bank proofUrl and manual card identity fields | TopupWrite proofFilePublicId, enabledChannels capability list | Private owned proof; unsupported manual channels hidden/disabled, no automatic card processing or identity-document collection |

## Shared UI state/error contract

`undefined` while Clerk/queries attach means loading. It is not an empty wallet, logged-out user or permission denial. Null source profile becomes explicit bootstrap/onboarding; lists become successful empty pages; optional own-offer/empty chat map only documented 404 to an empty state. Other 404s render unavailable navigation, not an infinite spinner. Mutation errors retain user input and do not optimistically display success before server commit.

Use existing ApiErrorResponse fields: timestamp, status, error, code, message, path, requestId, optional details. The current backend uses local-date-time error timestamps; do not silently relabel them as UTC. New domain event/entity timestamps are instants. AP-0025 normalization is not assumed merged. The facade should preserve envelope compatibility while adding explicit domain codes:

| HTTP | Existing/shared code | Target additional code / UI action |
| --- | --- | --- |
| 400 | INVALID_REQUEST / VALIDATION_ERROR | Field hints in details; keep draft and attachments |
| 401 | AUTHENTICATION_REQUIRED / AUTHENTICATION_FAILED | Reauthenticate/exchange once; clear previous user's protected cache |
| 403 | ACCESS_DENIED | SUSPENDED where safe; show safe denial; never auto-retry a role/ownership failure |
| 404 | RESOURCE_NOT_FOUND | Unavailable entity; optional own-offer/empty-chat special cases only |
| 409 | CONFLICT | STALE_VERSION, IDEMPOTENCY_CONFLICT, REQUEST_CLOSED, ALREADY_OFFERED, WALLET_INSUFFICIENT, WALLET_MAX; refetch or offer top-up/correct input |
| 429 | RATE_LIMITED | DAILY_REQUEST_LIMIT / DAILY_OFFER_LIMIT and retry/reset metadata in details; respect reset and bounded backoff |
| 503 | Target DEPENDENCY_UNAVAILABLE | Keep draft; safe read retry, mutation retry with same key only; never treat dependency failure as empty data |
| 500 | INTERNAL_ERROR | Safe message/requestId; do not show exception/provider internals |

The OpenAPI Error.code string accommodates these additions but does not assert every existing endpoint already emits them. Domain code activation belongs to the owning runtime tasks and contract tests. Suspension checks must be independent of role and ownership.

## Non-Convex and local interactions

- Google SSO/callback aliases: `app/(auth)/sign-in.tsx`, `app/(auth)/sso-callback.tsx`, `app/callback.tsx`; preserve callback navigation while replacing metadata-based authorization with `/me` bootstrap. Root index and tab layouts wait for session/bootstrap.
- Profile sign-out: unregister this installation then clear canonical session/cache and invoke provider sign-out. Removal failure is handled safely without retaining another user's token binding on next login.
- Media upload: `useCloudinaryUpload` currently signs then posts directly to Cloudinary. Replace the action plus HTTP transfer with owned multipart media upload, then attachment finalization. OpenAPI `/media` is not a signature endpoint; do not reuse raw cloudinary URL authorization. React Native images need authenticated headers or short-lived URLs; proof URLs stay private.
- Local settings: theme toggle, device language selection, cache clearing and app version are local. Preferred language also syncs to Java. Cache clearing is not account deletion or wallet/quota reset. Privacy/security is informational plus the HelpSupport link; no deletion/export API is invented.
- Wallet proof handoff: source WhatsApp/external contact launch is a client navigation choice, not backend verification. Returned configured instructions must avoid exposing private proof URLs to unrelated users.
- No active import uses the placeholder `lib/api/hooks.ts` or mock `hooks/useAuth.ts`. The unused profile-image hook references a missing `api.storage` module; its two calls are recorded as dormant, not required active operations. Active avatar writes use `api.files.saveAvatar`.
- Recharge token issuance/redemption and admin/backoffice mutations exist outside the active mobile call set. Keep AP-0070 and minimal operator funding/support contracts planned, but do not add phantom mobile screens to the inventory.

## Acceptance/recovery examples

1. New buyer creates a vehicle+NEW_OR_USED request with owned image: valid 201, one quota unit, OPEN allocation; seller feed includes it.
2. Two sellers offer: each reserves its own exact commission. Buyer acceptance chooses one and releases the competitor's hold atomically; selected hold remains and no purchase payment is asserted.
3. Either confirmation order and simultaneous retries: only second distinct confirmation completes fulfillment and captures once; history/timeline/badges refetch server state.
4. Cancel eligible request: all pending offers/holds converge; failed storage cleanup is durable and cannot erase ledger/audit. Concurrent acceptance prevents destructive removal.
5. Expired credentials, foreign UUID, stale version, unsupported channel and provider/storage outage: safe errors, no leaked private data and no partial sensitive successful outcome.
