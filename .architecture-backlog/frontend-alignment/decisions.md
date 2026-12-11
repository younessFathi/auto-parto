# Frontend alignment — decisions and safeguards

## Recorded direction

The user authorized creation of a backend/frontend alignment backlog on 2026-12-11. The goal is to fit the Java backend to mobile workflows and connect the client. This authorizes planning those capabilities, not silently changing settled runtime policies or starting their implementation.

| ID | Topic | Planning direction / work to resolve | Owner and gate |
| --- | --- | --- | --- |
| D01 | Business source of truth | Java/PostgreSQL owns business state. Replace Convex queries/mutations/actions and reconcile live updates; do not dual-write independent stores. | AP-0054 contract; AP-0082 cutover proof |
| D02 | Identity | Preserve the Google sign-in journey. Recommended: retain Clerk as identity provider with verified issuer/audience/signature/subject mapping and server-owned roles. Compare direct canonical login before recording the final implementation choice; client metadata cannot grant admin. | AP-0054 decision; AP-0056 implementation blocked until recorded |
| D03 | Acceptance versus fulfillment | Preserve AP-0051/AP-0052 recipient authority and one accepted offer. Treat CLOSED/reserved as allocation state; add explicit fulfillment confirmations and completion. Specify API/display mapping and old-client compatibility. | AP-0054 state diagrams; AP-0063/AP-0064 |
| D04 | Commission lifecycle | Target the observed mobile 5% hold on offer creation, adjustment on editing, release on rejection/cancel/expiry, capture only after both confirmations. This extends the wallet; it does not charge on acceptance or collect the purchase price. Record rounding, expiry, lock order and atomic boundaries. | AP-0054 financial contract; AP-0066/AP-0067; do not enable offers before hooks are ready |
| D05 | Quotas and promotional funds | Observed defaults: 3 requests/day, 3 offers/day, Africa/Casablanca reset, 20 MAD minimum available balance and one 20 MAD welcome credit. Resolve deletion counting, eligibility, configuration, and whether the observed 1000 MAD bound limits balance, top-up or both. Promotional authority is separate from user self-credit. | AP-0054 policy; AP-0068 |
| D06 | Funding and channels | Reuse AP-0050 verified admin funding. Top-up submission/proof does not prove settlement. Token issuance is privileged. Determine which bank/card/tashilat/voucher labels represent supported manual workflows and which need explicit unavailable states. No new payment gateway is selected. | AP-0054 channel matrix; AP-0069/AP-0070 |
| D07 | Files | Preserve FileStorage/SeaweedFS and staged lifecycle; add missing purposes. Choose authenticated image headers or short-lived URLs and retain private proof access. Cloudinary coexistence, if needed for development, has an explicit end condition. | AP-0054 visibility contract; AP-0071/AP-0072 |
| D08 | Push and live data | Recommended push path is an Expo adapter for current Expo tokens; alternatively switch client to native tokens with device proof. Keep business cache events distinct from user notification preferences; notification SSE alone is not complete Convex parity. | AP-0054 transport decision; AP-0074/AP-0083 |
| D09 | Notification categories | Explicitly map deals/requests/messages/system to channel AND type policy from AP-0053; document inbox persistence versus optional delivery. Locale en/fr/ar with safe fallback; OTP remains outside optional business preferences. | AP-0054 semantics; AP-0073/AP-0075 |
| D10 | Deletion, suspension and privacy | Agree edits/cancellation/removal around acceptance/completion and suspension. Prefer logical removal where commitments/ledger/audit require retention; do not copy destructive Convex cascades blindly. Account exports/removal exist only if an actionable UI/contract requires them. | AP-0054; AP-0061/AP-0080 |
| D11 | Reviews and chat | Preserve participant-only conversations and completed-deal buyer reviews. Define chat eligibility by lifecycle, retention, review visibility and required operator handling. Avoid an unrelated admin UI project. | AP-0054; AP-0076–AP-0080 |
| D12 | Timeline truth | Acceptance is not proof of part delivery, buyer payment or external settlement. Define the existing payment/fulfillment labels using only verifiable events; adjust labels if needed rather than invent facts. | AP-0054; AP-0065/AP-0082 |
| D13 | Integration baseline | Reconcile actual latest approved backend changes and mobile SHA; do not implement on the older design branch or trust stale Done/In Progress labels as runtime evidence. | AP-0055 |

## How decisions become executable

AP-0054 records concrete API shapes, state/role matrices and policy outcomes with source evidence and the user's direction. Routine implementation choices can be resolved by the delivery team. If refinement exposes a genuinely new product scope or a conflict with an existing explicit owner policy, record the precise alternatives and obtain the needed owner decision before dependent runtime work; independent planning can continue. No unanswered decision is treated as approval by elapsed time.

Until then the values above are observed targets and recommendations. They are not claims that these capabilities exist or that ambiguous limits have been approved. Tickets affected by unresolved choices remain blocked even after their code prerequisites exist.

## Security and integrity boundaries

- Derive owners/roles from canonical authenticated identity, not supplied user/clerk IDs or editable provider metadata.
- Enforce authentication, actor role, ownership, suspension and lifecycle independently on each sensitive path.
- Store/calculate money only as exact integer minor units plus currency. `100 MAD = 10000` minor units; `5 MAD = 500` minor units. UI parsing must not introduce floating-point money calculations.
- Persist balances, reservations, ledger entries, idempotency and state transitions with constraints/transactions; specify lock order to prevent deadlocks across acceptance, cancellation and completion.
- Preserve auditable funding authority and globally unique confirmed references. No seller self-credit, automatic screenshot approval or user token minting.
- Bound pagination, searches, counters, buffers, subscriptions, retries and cleanup. Recovery must work after app, worker and Redis restart across instances.
- Keep secrets and personal/payment evidence out of logs, fixtures and documentation. Use synthetic test identities and protected proof retrieval.
- No production data migration is presumed: the project is in active development. Any actual import or reset must be specified separately and preserve required ledger/audit integrity.

## AP-0054 refinement outcome (2026-12-11)

[Workflow contract](../../docs/mobile-contract/workflows.md) and [wire mapping](../../docs/mobile-contract/mapping.md) now record the target. D02 technical choice is retained Clerk with dedicated verified credential exchange to the existing canonical JWT, not direct acceptance of Convex tokens. D03 separates allocation from fulfillment. D04 specifies 500 basis points and exact nonnegative half-up rounding; automatic offer expiry remains disabled until a TTL is selected. D05 records the actual source inconsistency: bank confirmation and top-up amount enforce 1000 MAD, token/welcome flows do not uniformly enforce it. Uniform cap, no-refund quota counting and welcome eligibility remain decisions for AP-0068/AP-0070. D06 leaves unsupported manual channels disabled; D09 delivery/inbox toggle policy and D10 destructive retention remain explicit runtime gates. The privacy screen has no actionable account delete/export controls, so none is inferred. Design completion is not approval of unresolved policy changes.

AP-0055 baseline refinement is complete: refreshed main2070093 and mobile79b8e5e are pinned in [baseline evidence](../../docs/mobile-contract/baseline.md). D13 is resolved for this feature; later deliveries must recheck current base movement. This does not resolve the recorded D05/D06/D09/D10 product gates or establish runtime verification.
