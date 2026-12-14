# Mobile seller store

AP-0058 adds opt-in seller store APIs for the React Native mobile client. The feature uses the canonical mobile session and PostgreSQL seller profile; it does not add another authentication or persistence path.

## Endpoints

- `GET /api/v1/mobile/me/store` reads the authenticated seller's draft or completed store.
- `PATCH /api/v1/mobile/me/store` updates the caller's store. Send `Idempotency-Key` and the current `expectedVersion`.
- `GET /api/v1/mobile/stores/{sellerPublicId}` returns the public-safe projection to a fully onboarded authenticated mobile user.

The write is a partial update. Omitted fields keep their current values. `clearCoordinates` clears both coordinates; otherwise latitude and longitude must be sent together. `clearThumbnail` removes the optional thumbnail. Store name and address are required to complete the store, and completion cannot be undone. Thumbnail upload and finalization remain owned by AP-0071; the store API accepts only an active, owned file reference with the store purpose.

The owner response includes draft fields and version. The public response omits private account data and returns `ratingAggregate: null` and `sellerOfferSummary: null` until their owning work supplies those projections. Incomplete, locked, or missing stores are hidden as 404 from the public endpoint; an unavailable but complete store remains visible with `isStoreAvailable: false`.

Mutations lock the canonical user row, validate the persisted seller role and account state, compare versions, record audit entries and save idempotent responses in one transaction. A failed write rolls back the store, audit and idempotency changes together. Store completion updates the AP-0057 mobile onboarding flag. These APIs do not enable offer creation: the commission and quota release gates remain with AP-0066 through AP-0068.

The APIs are disabled by default. Enable them only with the existing mobile-auth feature flag (`auth.mobile.enabled=true`) and the required mobile identity configuration. See [mobile authentication](mobile-authentication.md), the [OpenAPI contract](mobile-contract/openapi.json), and [alignment backlog](../.architecture-backlog/tickets/AP-0058-mobile-seller-store.md).
