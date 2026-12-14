# AP-0058 Implementation Plan: Seller Store Setup and Public Store Views

## Objective

Implement backend support for sellers to configure and reopen their store, and for users to view approved public store details. The backend remains authoritative for ownership, seller status, availability, and onboarding progress.

## Approved baseline and prerequisites

This plan targets `github/main` at **`dea83e3`** (AP-0057 merged on 2026-12-14), not the older local checkout reviewed in `docs/plans/reviews/2026-12-14-AP-0058-mobile-seller-store-plan-review.md`. At that baseline:

- AP-0054 is **Done** and its mobile policy decisions are recorded in `.architecture-backlog/frontend-alignment/decisions.md`.
- AP-0057 is **Done**; migration V18 adds `app_users.mobile_store_completed`, profile-completion constraints, and audited app-user updates.
- AP-0058 is **Ready** and depends on AP-0057.
- AP-0071 remains **Blocked** and owns safe upload/attachment lifecycle and file purposes, including store thumbnails.

Before implementation, fetch the latest `main` and verify these states and relevant schema are still present. Do not use the stale worktree status cited by the review as the implementation baseline.

## Scope

- Persist and validate store name, address, coordinates, place reference, thumbnail attachment reference, and availability.
- Provide private owner read/update behavior and a separate public store read behavior.
- Complete the seller store onboarding step only after required store data and attachment requirements pass server-side validation.
- Define and test seller/store eligibility for offer publication without enabling mobile offer writes before AP-0066–AP-0068 financial and quota gates pass.
- Keep wallet, provider identity, internal database IDs, and private profile data out of public store responses.

Out of scope: mobile-client cutover, geocoding, upload and delivery APIs, and computing ratings or seller offer summaries. The public DTO must still include stable nullable placeholders for rating aggregates and seller offer summaries as required by AP-0058; later owning tickets may populate them. Arbitrary thumbnail URLs, object keys, and paths are never accepted.

## Implementation gates and contract decisions

### Gate A: Reconfirm the approved contract

The current mobile account-completion UI requires store name and address and labels the thumbnail optional. Recheck those fields against AP-0054 and the pinned client before implementation. Confirm lengths, coordinate precision, place-reference semantics, availability behavior, public location precision, and public response fields. Record any contract change before implementation; do not treat an unresolved policy as already approved.

### Gate B: Coordinate the thumbnail schema with AP-0071

The current `files` target constraint permits request/listing files and AP-0057 avatar files; it has no seller-store purpose. AP-0058 must not invent a competing file purpose or claim that a UUID alone is a valid owned image.

AP-0071 owns upload/finalize/delivery and cleanup workflows. AP-0058 explicitly owns the shared database purpose/ownership foundation for seller-store thumbnails in its V19 migration: the one-file-one-purpose constraint, seller ownership reference, and active-image validation boundary. This avoids duplicate schema work when AP-0071 later adds its upload lifecycle. AP-0071 remains a prerequisite for actually uploading or delivering thumbnails, not for AP-0058 optional-reference support.

The pinned mobile UI marks the thumbnail optional. A missing thumbnail therefore does not block store completion. If a reference is supplied, it must satisfy the attachment rules below. AP-0058 does not add image upload, Cloudinary support, or delivery URLs. Tests seed valid file metadata through PostgreSQL; AP-0071 will add the user-facing upload/finalize path.

Attachment lifecycle expected at the AP-0058 boundary:

- Attach/replace only with an **ACTIVE** store-purpose file owned by the authenticated seller.
- Reject foreign, pending, tombstoned, request/listing/avatar-purpose, or otherwise invalid references without changing the store.
- Replacement changes the store reference atomically; AP-0058 does not delete the former object or bypass storage cleanup.
- Clearing is allowed because the pinned UI contract makes thumbnails optional. It detaches the reference; AP-0071 owns safe object cleanup.
- Database constraints and transactional checks enforce owner and purpose; a public DTO never returns storage paths or private object keys.

## Architecture and implementation steps

### 1. Add persistence and database constraints

Inspect the merged-baseline `seller_profiles` schema, audit triggers, `app_users` status/role constraints, and the AP-0071 file design. Prefer extending the existing one-to-one seller profile for store attributes rather than creating a duplicate seller identity. Keep store fields nullable while the store step is incomplete.

Add a migration with bounded text fields, coordinate range checks, place-reference limits, explicit availability/completion invariants, and the coordinated thumbnail foreign-key/ownership rule. Reuse `app_users.mobile_store_completed`; do not add a second completion authority. Preserve existing audit behavior and ensure the seller profile mutations are auditable.

### 2. Implement the transactional owner workflow

Add persistence/service operations that:

- Derive seller identity from the canonical authenticated principal; accept no owner ID in the write body.
- Require seller authority and verify account status and ownership at the persistence boundary.
- Validate required fields, bounds, availability transitions, and active owned thumbnail purpose.
- Update the seller store, audit state, and `mobile_store_completed` atomically.
- Preserve incomplete drafts. A failed validation or attachment must leave the prior store and completion state unchanged.
- Use the AP-0057 mobile version for optimistic concurrency, or a store-specific version if the agreed API requires independent versioning. Stale updates return 409; never silently overwrite a concurrent edit.
- Return safe 400/401/403/404/409/503-style errors using existing application conventions, without leaking internal exception details.

A completed store cannot regress to incomplete through a normal edit. Required fields cannot be cleared once completion depends on them; reject such writes and preserve the last valid state. Marking the store unavailable does not undo onboarding completion. Suspension is represented by account status and blocks publication; it does not erase store data.

### 3. Define public visibility and response behavior

All mobile store endpoints, including the public-safe store projection, require a valid canonical authenticated mobile session. “Public” means visible to any authorized mobile user; it does not mean anonymous. An unauthenticated request returns 401 before store visibility is evaluated. Test authentication failure separately from the following authorized-read matrix.

Use separate private owner and public DTOs. An active seller owner can read an incomplete draft and update it subject to account/role policy. Non-active sellers follow AP-0057’s suspended-user policy: only the safe bootstrap read remains available; store read and mutation return 403. Public visibility follows this matrix:

| Store/account state | Owner read | Public read | Offer publication |
| --- | --- | --- | --- |
| No seller/store record | 404 | 404 | Denied |
| Seller onboarding/store incomplete | Owner may read draft | 404 (do not reveal draft details) | Denied |
| Account not `ACTIVE` (suspended/locked/inactive) | 403 for store read/write; AP-0057 safe bootstrap remains available | 404 (hide restricted store) | Denied |
| Active, complete, available store | 200 with editable owner fields | 200 with approved public fields and `available=true` | Eligible only after the financial/quota release gate below |
| Active, complete, unavailable store | 200 with editable owner fields | 200 with approved public fields and `available=false` | Ineligible |

Public DTOs exclude phone, wallet, provider identity, internal IDs, credentials, and private account/profile data. Return 404 for absent, incomplete, or non-active stores so draft and restricted store details are not exposed. Include `ratingAggregate: null` and `sellerOfferSummary: null` in every public store response until their owning tickets provide those values; do not omit the fields or invent zero-valued aggregates.

### 4. Preserve the offer financial release gate and define eligibility ordering

AP-0058 may define and test whether a seller/store is eligible, but it must not enable mobile offer-create/publish writes. AP-0054 D04 and D05 prohibit enabling those writes before commission holds/releases/capture and request/offer quotas are implemented and verified together by AP-0066, AP-0067, and AP-0068. Keep the mobile offer write path disabled or feature-gated until those hooks and combined invariants pass their required tests. Do not claim AP-0058 alone authorizes offer publishing.

For the eligibility check that later offer publication will use, trace the current offer-create/publish path and ensure its database transaction checks seller account status, store completion, and availability together with the offer write. Store edits, suspension, and publication must serialize on the canonical app-user row (or another single documented lock/version boundary) and use guarded updates.

Define the race outcome: whichever transaction acquires the shared state lock and commits first establishes the state observed by the other. If suspension/unavailability commits first, publication is rejected. If publication commits first, the offer was eligible at that commit; later suspension/unavailability must apply the existing offer lifecycle policy. This concurrency rule is exercised when the gated write path is enabled with AP-0066–AP-0068. Do not rely on a preflight check performed outside the publishing transaction.

### 5. Expose APIs and update documentation

Add authenticated endpoints for owner current-store read/update and for the public-safe store projection keyed by the seller’s public identifier. Both require canonical mobile authentication; the public-safe projection uses the visibility rules above. Use explicit DTO mapping, validation, authorization, and documented status behavior. Update the OpenAPI contract and AP-0058 tracking with verified routes and implementation evidence.

## Acceptance criteria mapping

| AP-0058 criterion | Implementation evidence |
| --- | --- |
| Store fields, location, thumbnail reference, and availability persist with bounded validation | Migration constraints, service validation, owned active store-purpose attachment integration tests |
| Separate owner-edit and public-read DTOs, authenticated access, and required stable placeholder fields | Controller tests including unauthenticated 401, DTO privacy assertions, placeholder shape assertions, contract validation |
| Only the owner edits; suspended/incomplete/unavailable sellers follow the contract | Security tests, visibility matrix tests, transactional offer-publication tests |
| Completion and availability persist without granting admin access or exposing private data | Atomic PostgreSQL tests, role/ownership checks, public DTO privacy tests |

## Test plan

Add tests alongside each implementation increment so every commit remains reviewable and testable.

- **Persistence/migration:** required-field bounds, coordinate bounds, completion constraints, thumbnail purpose/owner/status FK behavior, existing profile compatibility, and audit records.
- **Owner API/service:** valid save and reopen, partial drafts, required-field clearing rejection after completion, stale-version conflict, concurrent writes, other-seller/buyer denial, suspended writes denied, dependency failure rollback.
- **Store read APIs:** unauthenticated owner and public-safe requests return 401. For authenticated requests, test the matrix cases for missing, incomplete, non-active, complete/available, and complete/unavailable stores; assert 404/200 as specified and assert private fields never appear. Assert `ratingAggregate` and `sellerOfferSummary` keys are present with null placeholders.
- **Thumbnail:** valid owned active attach/replace, optional clear behavior per confirmed contract, and foreign/pending/tombstoned/wrong-purpose rejection; verify no partial store/completion mutation.
- **Offer eligibility and release gate:** test the eligibility predicate for complete/available versus incomplete/unavailable/non-active sellers. Assert AP-0058 does not enable mobile offer writes before AP-0066–AP-0068. Add publication and concurrent suspension/unavailability tests with those financial/quota hooks before enabling the write path.
- **Required repository checks:** `./mvnw -B test` and, with Docker, `./mvnw -B verify`; API contract validation and `git diff --check`. Report missing Docker honestly.

## Reviewable commit sequence

1. Coordinated store schema/purpose constraints and persistence, with migration tests.
2. Transactional owner workflow and private API, with unit/controller/PostgreSQL tests in the same increment.
3. Public visibility behavior and offer-publication gate, with visibility/security/concurrency tests in the same increment.
4. OpenAPI, backlog evidence, and documentation aligned to the verified behavior.

Create the branch in the main repository checkout so the changed files are directly visible to the user. Keep unrelated working-tree changes out of each commit.

## Dependencies and sequence

- AP-0054 and AP-0057 are complete at baseline `dea83e3`; AP-0057 provides the identity/profile and `mobile_store_completed` foundations.
- AP-0071 is currently Blocked and owns upload/finalize/delivery/cleanup lifecycle. AP-0058 owns the shared store-thumbnail purpose/ownership schema foundation; AP-0071 must reuse it and add the actual upload lifecycle later.
- Ratings and offer summaries belong to their owning tickets; do not invent those business rules here.
- The roadmap places AP-0066–AP-0068 before AP-0058 in one valid dependency-respecting sequence. AP-0058 is marked Ready, but this does not waive AP-0054 D04/D05: mobile offer writes remain disabled until commission and quota hooks are implemented and jointly verified. AP-0058 may implement/test store eligibility without enabling offer publication.

## Review finding disposition

- **Baseline:** corrected to merged `github/main` commit `dea83e3`; ticket states and V18 evidence above are explicit. Recheck latest main before implementation.
- **Thumbnail dependency:** AP-0058 owns the shared purpose/ownership schema; AP-0071 owns upload/finalize/delivery/cleanup. The mobile UI confirms thumbnails are optional, with attach/replace/clear/reject behavior specified above.
- **Visibility:** explicit owner/public/publication matrix added, with draft and non-active stores hidden publicly and unavailable complete stores visible with availability false; confirm against AP-0054 before coding.
- **Concurrency:** completion regression, stale edit, shared-row lock, publication ordering, and test cases are specified.
- **Commit quality:** tests are included with each implementation increment rather than deferred to the final commit.
- **Iteration 2, authentication:** public-safe store reads require canonical mobile authentication; unauthenticated requests return 401 separately from authorized visibility outcomes.
- **Iteration 2, financial release gate:** AP-0058 defines store eligibility but cannot enable mobile offer writes ahead of AP-0066–AP-0068 combined financial/quota hooks.
- **Iteration 2, placeholders:** public responses always contain `ratingAggregate` and `sellerOfferSummary` as null until their owning tickets populate them, as required by AP-0058 AC2.


## AP-0058 implementation selection

For this increment, AP-0058 owns the V19 store-purpose media schema foundation (owner and purpose constraints); AP-0071 remains responsible for upload, finalization, delivery, and cleanup. This choice is based on the pinned UI where the thumbnail is optional. Store completion requires store name and address; a supplied thumbnail must be an active, owned store-purpose image. Store reads require canonical mobile authentication, with the public-safe projection available to any authenticated, fully onboarded mobile actor. The public DTO always includes `ratingAggregate: null` and `sellerOfferSummary: null` until later owning tickets populate them. AP-0058 will test store/offer eligibility but will not enable mobile offer writes ahead of AP-0066–AP-0068.
