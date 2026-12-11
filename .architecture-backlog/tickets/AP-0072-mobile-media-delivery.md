# AP-0072 Provide mobile-compatible media retrieval and cleanup

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F19 Mobile Media](../features/F19-mobile-media.md)
- **Linked Tickets:** [AP-0071](AP-0071-mobile-owned-media-uploads.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `lib/cloudinary.ts; hooks/useCloudinaryUpload.ts; backend ImageController`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a mobile user, render authorized images reliably in cards, galleries and profiles.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Define an authenticated image-loading or short-lived signed-URL strategy usable by React Native Image; retain ownership/visibility controls for private proofs.
2. Return required thumbnails/primary-image/order metadata and bounded galleries; public marketplace visibility must not expose private attachments.
3. Handle expired links, loading errors, cache invalidation and replaced images; reject path traversal and storage/internal-ID disclosure.
4. Entity removal/replacement triggers retryable cleanup after references and retention requirements are satisfied; proof/audit retention follows AP-0054.

## Test Scenarios

1. Given marketplace and private-proof images, when requested by allowed actors, then they render using the documented mobile strategy.
2. Given expired access, removed files, another user proof or cleanup restart, when retried, then permissions and eventual cleanup remain correct.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
