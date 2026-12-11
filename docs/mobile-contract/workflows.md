# Workflow, authority and policy contract

This document describes target behavior for AP-0054. None of the new capabilities is implemented here. Existing F13 recipient decision authority, atomic allocation, notification intents and trusted funding remain the baseline. [OpenAPI](openapi.json) supplies exact wire schemas; the [decision register](../../.architecture-backlog/frontend-alignment/decisions.md) identifies product-policy gates.

## Identity and onboarding

Retain the Google sign-in UX through Clerk. Proposed implementation: a customized session-bound provider JWT with audience `auto-parto` is verified at `/auth/mobile/exchange`, then exchanged for the existing canonical application JWT. A Convex-audience token is not accepted. Verify configured issuer, allowed algorithm, signature/JWKS rotation, audience, expiry and subject with bounded key-cache and clock-skew behavior; fail closed on unknown/unverifiable keys. Never infer identity from an unverified email or a client-supplied clerkId. Unique `(provider, subject)` mapping and provisioning are transactional/idempotent. Existing accounts require an explicit secure linking flow, never automatic email-only linking.

First login creates an UNASSIGNED bootstrap identity. AP-0056 must explicitly support a short-lived least-privilege bootstrap principal limited to `/me` and onboarding; it cannot access marketplace or wallet commands. Do not grant a buyer/seller role merely to work around bootstrap. Only incomplete onboarding may choose BUYER or SELLER; completing required fields locks this selection under server authority. Ordinary profile writes cannot set ADMIN, suspension, provider identity or account status. Store onboarding requires a seller and valid store fields. Metadata such as `unsafeMetadata.onboarding_completed` may be a client hint during transition but never authorizes server actions. Session refresh repeats verified exchange; logout clears this installation's push registration, tokens and actor-scoped cache. Canonical token lifetime/revocation limitations and suspended-user lookup must be resolved/tested in AP-0056; no live credential configuration is changed here.

Authentication OTP and protected admin issuance remain separate existing flows. The exchange is rate limited. Profile bootstrap is allowed for the suspended user to display a safe account state; protected mutations are denied for suspended actors, with administrative/support handling explicitly constrained. The privacy/security page contains information and a HelpSupport link, not an account deletion/export control. No new deletion/export endpoint is inferred; any later requirement must specify provider revocation, commitments and ledger/audit retention in AP-0080.

## Actors and visibility

| Actor | Allowed business operations | Boundaries |
| --- | --- | --- |
| Buyer | Own requests, inspect offers to those requests, accept/reject, confirm receipt, review own completed deal | Cannot create seller offers, fund self, see unrelated private offers/chat/proofs |
| Seller | Discover eligible requests, maintain own store/offers, confirm own fulfillment, own wallet/top-ups | Cannot accept own request offer, submit on closed requests, inspect competitor private details or approve funds |
| Either participant | Own conversation/history, read their deal and notifications | Relationship check is independent of role; guessed UUIDs confer no access |
| Admin/operator | Existing trusted funding plus separately scoped token/support handling | No ordinary metadata promotion; no override of F13 decision rights or automatic purchase-price processing |
| Unauthenticated | Provider login/credential exchange and existing allowed public routes | Mobile store/request API data is authenticated in this design; no implicit public proof URLs |

Public-safe projections contain display name/avatar, store details and intentionally shared marketplace content. Email, phone, wallet, provider subject, funding reference/evidence and support text are private unless an explicit contract permits them. Store address/geolocation is deliberately seller-published; private account address is not copied into it automatically.

## Request and offer state machines

Allocation, offer decision and fulfillment are separate persisted concepts. Do not overwrite existing CLOSED semantics to mean delivery completed.

| Event / actor | Preconditions | Atomic state and money effects | Notification intents / retry |
| --- | --- | --- | --- |
| Create request / buyer | Onboarded, active, quota available, valid vehicle/condition/media | Allocation OPEN; display awaiting_for_sellers; count one successful create | Bounded eligible-seller fan-out, never all-user collection; replay returns same request |
| Edit request / owner | OPEN, display awaiting_for_sellers, no PENDING/ACCEPTED offer, matching version | Update fields/media; no quota refund or second create | No fictitious lifecycle event; stale edit 409 |
| Create offer / seller | OPEN request, active eligible seller/store, no own live offer, quota and funds | PENDING offer, commission HELD, display picked_by_sellers; one quota unit | Notify owning buyer; write/hold/quota/intents commit together |
| Edit offer / owner | PENDING and target OPEN, matching version | Update fields and hold delta together; no negative availability | Notify owning buyer of a material update under category policy; failure rolls back both |
| Reject offer / request buyer | Recipient, PENDING, matching version | REJECTED and hold RELEASED; if no pending/accepted offers remain, request displays awaiting_for_sellers | Notify owning seller once; repeated key returns prior result |
| Cancel pending offer / participant | Existing F13 actor rule, PENDING | CANCELLED and hold RELEASED; update derived request display | Notify counterpart; retain existing listing-origin permissions outside this mobile facade |
| Accept offer / request buyer | Recipient, PENDING, OPEN target, matching version | Selected offer ACCEPTED; request allocation CLOSED; competing PENDING offers REJECTED and holds RELEASED; selected hold stays HELD | Preserve two F13 participant intents. One winner under target-first locks; replay has no duplicate effects |
| Confirm buyer / owning buyer | Selected ACCEPTED offer, eligible active participant | Set buyer confirmation/timestamp once | Notify counterpart; matching/replayed version rules documented in implementation |
| Confirm seller / owning seller | Same accepted deal, seller owner | Set seller confirmation/timestamp once | Notify counterpart |
| Second confirmation / either authorized party | Both confirmations true in the transaction | Fulfillment COMPLETED; request display completed; commission CAPTURED once; decision remains ACCEPTED | Completion intents durable; simultaneous/repeated calls cannot double-capture |
| Cancel request / owning buyer | OPEN, no accepted commitment, matching version | Allocation CANCELLED, display cancelled; pending offers REJECTED and holds RELEASED | Notify affected sellers; request/offer/holds/intents agree after retry |
| Remove request / owning buyer | No accepted/completed commitment under proposed retention rule | Logical removal and durable bounded cleanup; retain ledger/audit and required history | Not physical financial-history deletion. Final cancelled/rejected removal semantics remain D10-gated |
| Expire pending offer / system | Only after an explicitly selected expiry policy | EXPIRED and hold RELEASED once | Durable bounded worker and participant intent; no arbitrary TTL selected here |

Current Convex expiry is an enum but no scheduled offer-expiry behavior was established by the inspected functions. Keep automatic expiry disabled until D04 specifies TTL and effects. Accepted deal cancellation, disputes, refunds and forced confirmation are not silently invented. Those operations remain unavailable pending separately recorded policy. Version/idempotency replay distinguishes the same request key from a new stale request: same-key replay returns the original outcome, new stale key returns 409 and requires refetch.

Request display mapping: OPEN with zero pending offers -> awaiting_for_sellers; OPEN with pending offers or selected accepted fulfillment not complete -> picked_by_sellers; completed fulfillment -> completed; CANCELLED -> cancelled. A selected accepted request is not discoverable even while its mobile display remains picked_by_sellers. Offer display: PENDING -> active; ACCEPTED -> accepted until fulfillment completes, then completed; REJECTED -> rejected; EXPIRED -> expired. CANCELLED maps to the existing rejected visual with an explicit cancellation reason until AP-0082 supplies a dedicated visual; do not rewrite persisted decision history.

## Money, holds, funding and quotas

A seller wallet is total balance, reserved balance and available balance: `available = total - reserved`, all in integer minor units plus currency. Creating a 100 MAD offer holds 500 minor units (5 MAD) without changing total. Rejection releases the hold; final dual confirmation debits total by 500 and removes that hold. Purchase price is never transferred or marked paid by this commission workflow. Editing a pending offer changes its hold by the exact commission delta, atomically with the price. Target -> offer -> involved wallets -> reservations/ledger is the proposed shared lock order; AP-0066/AP-0067 must validate it against all funding/cancel/confirmation paths before implementation.

For nonnegative integer minor amount `a`, 5% commission uses exact half-up rounding to the nearest minor unit: `floor((a * 500 + 5000) / 10000)` with arbitrary-precision intermediate arithmetic, then checked int64 conversion. Examples: 1 MAD -> 5 minor; 0.10 MAD -> 1 minor at the half-unit boundary; 100 MAD -> 500 minor. Source offer minimum is 1 MAD; sub-minimum examples test rounding, not offer eligibility. Do not convert through binary floats. UI source prices are decimal MAD numbers today; the cutover must parse decimal text into exact minor-unit strings, and display by exact scale formatting.

| Rule | Observed mobile behavior | Target / decision state |
| --- | --- | --- |
| Commission | 5% via floating-point rounding | 500 basis points and exact half-up rule above; proposed mathematical equivalent for nonnegative values |
| Minimum offer price | 1 MAD in assertCanCreateOffer | 100 minor units for offers; validate input before hold calculation |
| Seller minimum availability | 20 MAD before offer creation, also enough for full commission | Require available >= 2000 and >= commission; no check of total as a substitute |
| Welcome credit | 20 MAD once per seller wallet, automatically claimed by screens | One promotional entitlement per canonical seller, separate trusted ledger authority; onboarding eligibility/abuse policy remains D05-gated |
| Maximum | Top-up request <=1000 MAD; bank confirmation rejects resulting balance >1000 MAD; token redemption/welcome do not consistently check it | Record the inconsistency. Recommended uniform 100000-minor total cap, but D05 blocks cap-sensitive AP-0068/AP-0070 until an explicit scope decision; do not claim existing uniform enforcement |
| Quotas | Default 3 requests/day (configurable 1..20), 3 offers/day; Africa/Casablanca; source counts surviving created rows and optional admin reset timestamp | Preserve timezone/configurable bounds; recommended durable successful-create counters with no refund on deletion. D05 records that this changes source deletion counting and needs resolution before AP-0068 |
| Top-up | Pending submission; manual verified confirmation credits | Preserve AP-0050 admin role, globally unique funding evidence and idempotency. Proof image or client channel selection does not prove settlement |
| Channels | bank/transfer/card/tashilat labels, some sensitive manual fields | BANK/TRANSFER target first; CARD_MANUAL/TASHILAT disabled capabilities until D06 selects the manual handling and minimum necessary fields. Do not copy CNIE or card data by default |
| Recharge | Backend function, 30-day token expiry; no active mobile redemption call | AP-0070 remains planned scope, not an active UI operation; privileged issuance, hashed single use, concurrent atomic redemption; cap/entitlement decisions required |
| Voucher | 14-day source Tashilat expiry | Not a universal top-up TTL or offer expiry; disabled with that channel pending D06 |

Financial transitions, aggregate/reservation rows, immutable ledger, idempotency and notification intents must share a transaction, or an explicitly designed recoverable state machine that exposes no contradictory successful outcome. Source Convex contains permissive/destructive patterns; parity means matching the user journey while preserving backend integrity, not copying those patterns. No real funding, tokens or administrator identity is created by this contract.

## Notifications, chat, reviews and recovery

DEALS maps offer decisions/confirmation/completion; REQUESTS maps eligible request publication/cancellation; MESSAGES maps chat; SYSTEM maps wallet/support account events. AP-0075 must extend the known backend event-type registry explicitly. Keep channel AND type filtering from AP-0053 and OTP outside optional preferences. Proposed inbox records are durable business facts; optional push/SSE notification delivery can be suppressed while inbox read state persists. The exact UI toggle/inbox semantics is D09-gated before implementing delivery changes.

Choose an Expo delivery adapter for existing Expo tokens; never send them as native FCM registration tokens. Bind each installation/provider/token to the authenticated owner; removal at sign-out is owned and idempotent. Payloads use entity type/UUID and notification UUID, not private bodies. Invalid provider tokens are retired; provider failures follow bounded durable retry/dead-letter rules. Provider acceptance does not prove display on a device.

Business cache events are separately authorized reconciliation hints; they are not disabled by optional notification preferences. They cause bounded refetch, not client-side financial/state mutation. Reconnect/foreground/missed cursor reconciles pages and counts; duplicate/out-of-order events are safe. SSE is not assumed to replace all Convex subscriptions automatically.

Chat is participant-only and available for an eligible existing offer before completion, matching the current deal conversation journey. First message atomically creates the unique conversation; GET before it returns 404 that the client maps to an empty thread. Message writes use client message UUID and idempotency; read cursors advance monotonically and never mark unseen concurrent messages read. Deal removal cleanup/retention is D10-gated; no anonymous or cross-participant access is allowed. One review per completed deal, by its owning buyer, integer 1..5 and bounded text; aggregate updates are atomic. Support accepts a bounded authenticated message/reply email with a durable receipt and protected operator path.

Across flows, validation is 400, invalid credentials 401, role/ownership/suspension denial 403, unavailable resource 404, stale/state/key-payload conflict 409, quota/rate limit 429, dependency failure 503 and safe internal failure 500. Existing stable error-envelope fields are preserved. Planned domain codes are defined in mapping.md, not falsely claimed as existing implementation. Lookups/storage/provider failures never acknowledge sensitive work that did not commit. PostgreSQL owns durable state; Redis projections/counters must be rebuildable or recoverable with strict bounds. Restart tests must prove no duplicated funds, reservations, messages or notifications.

AP-0056 implements verified exchange/current-user bootstrap behind an opt-in flag; see [mobile authentication](../mobile-authentication.md). Use a customized session token with aud and sid, not a named custom JWT template, which cannot provide session-bound claims. Remaining workflow commands are still targets.
