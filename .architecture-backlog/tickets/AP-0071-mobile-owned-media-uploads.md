# AP-0071 Extend owned media uploads for all mobile entities

- **Status:** Blocked
- **Type:** User Story
- **Feature:** [F19 Mobile Media](../features/F19-mobile-media.md)
- **Linked Tickets:** [AP-0054](AP-0054-mobile-workflow-contract.md), [AP-0056](AP-0056-verified-mobile-identity.md)
- **Source:** User-authorized frontend-alignment backlog (2026-12-11); mobile `79b8e5e`: `hooks/useCloudinaryUpload.ts; convex/files.ts; convex/deals/create.ts; backend ImageController`; [initiative](../frontend-alignment/README.md).
- **Priority:** P1 — full mobile parity
- **Implementation:** Not started. Cross-repository mobile edits require the mobile repository's own contribution rules and write authorization/environment.

## Description

As a mobile user, upload images for my request, offer, profile, store or top-up through the backend storage abstraction.

## Dependencies and boundaries

Blocked until the linked prerequisite tickets provide the contracts or implemented capabilities needed by this increment.
The initiative [decision register](../frontend-alignment/decisions.md) also applies. References to later integration hooks do not waive their release dependency: no affected production write path is enabled before the combined invariant is verified. API names in planning are provisional until AP-0054; reuse existing domain services and completed architecture work.

## Acceptance Criteria

1. Cover request, offer, avatar, store thumbnail and payment-proof purpose with explicit ownership and safe attach/finalize rules for draft and existing entities.
2. Use the existing FileStorage/SeaweedFS boundary; any temporary Cloudinary coexistence has a documented end condition and does not become a second business source of truth.
3. Validate decoded content, size, type, safe paths and count limits; scan/validation failures cannot create active attachments.
4. Handle abandoned/repeated upload/finalization and object/database failures through the existing staged lifecycle and bounded durable cleanup.
5. Prevent attaching another user upload or a private funding proof to a public entity; return stable public file identifiers and states.

## Test Scenarios

1. Given each upload purpose, when uploaded/finalized, then the owning entity references a valid active file.
2. Given spoofed content, oversized files, foreign ownership or storage failure, when uploaded, then no unsafe attachment or unrecoverable orphan is created.
3. **Given** the completed increment, **when** its relevant dependency fails or an unauthorized actor retries it, **then** the documented failure/ownership behavior holds and no partial sensitive business mutation is exposed. For design-only work, verify these cases are specified in the resulting contract and linked implementation tickets.

## Definition of Done

The complete ticket is implemented; every acceptance criterion is satisfied; every executable test scenario is automated and passing; relevant migrations, indexes, configuration, observability and documentation are included; and the full applicable test and verification suites pass. Design-only AP-0054/AP-0055 require validated documentation and dependency evidence rather than invented runtime tests. No criterion or scenario may be silently deferred or weakened. Runtime delivery uses the coder/reviewer/DevOps workflow and exact-candidate approval gates. Ticket creation is not a claim of implementation, verification, publication or deployment.
