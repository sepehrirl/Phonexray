# Implementation Plan — Device Value AI Buyback Redesign

Spec: docs/plans/device-value-ai-buyback-redesign.md
Base: 9d1c980629a901fe1fbb352a4d4a17e28f0abdf1
Branch: feature/device-value-ai-buyback-redesign

## Global constraints
- Work only on this feature branch; do not merge or deploy.
- Preserve exact-variant market lookup and seller URL validation.
- No new third-party dependencies, permissions, or app-wide redesign.
- A buyback number must never be represented as a guaranteed offer. If only new listings are available, disclose that the number is a heuristic estimate derived from the new-market basis.
- Keep Kotlin, Compose BOM, Navigation Compose 2, and Cloudflare Worker versions pinned.
- Each task follows RED → GREEN and finishes with the relevant test suite.

## Task 1 — Characterize the existing screen and create regression coverage
1. Add tests for the used-condition assessment model and price-estimate policy before implementation.
2. Cover invalid/unknown answers, missing exact market basis, single-offer market data, and range formatting.
3. Verify that the existing market offer URL allowlist and exact variant behavior remain unchanged.
Expected: new tests fail for missing behavior and existing market tests remain green.

## Task 2 — Worker valuation contract
1. Extend the analysis request with structured used-device answers (battery, display, body, functionality, repair/liquid history, accessories).
2. Validate every enum, cap request size, and reject malformed or incomplete payloads.
3. Return a structured used-device assessment: estimate status, low/high Toman range, confidence, calculation basis, factors, and explicit non-binding disclaimer.
4. Derive any numeric estimate using a documented deterministic policy from the exact-variant new-market basis; AI may explain factors but must not invent or override numeric amounts.
5. If market data is unavailable or variant matching fails, return no numeric estimate.
6. Add Worker tests for validation, estimate boundaries, unavailable market data, and disclaimer.
Expected: Worker test suite passes; no price is returned for missing market evidence.

## Task 3 — Android repository and model contract
1. Add typed assessment answer/result models.
2. Serialize the guided answers to the Worker endpoint and parse the structured estimate safely.
3. Preserve cancellation, bounded response handling, exact model/variant validation, and error codes.
4. Add unit tests for request serialization and response parsing, including missing/invalid numeric fields.
Expected: Android unit tests pass; invalid payloads fail closed.

## Task 4 — Guided assessment experience
1. Replace the old four-condition selector with a one-question-at-a-time flow.
2. Add progress, back/edit, contextual follow-ups for damaged screen/repair history, and clear answer states.
3. Present the result with a strong estimated buyback range, confidence, factor breakdown, basis, and non-binding disclaimer.
4. Preserve loading, unavailable, retry, and error states.
Expected: Compose tests verify progress, branching, answer retention, and result disclaimers.

## Task 5 — Screen hierarchy, report removal, and theme polish
1. Make exact-variant market price the visual hero.
2. Keep seller offers and market evidence directly below it.
3. Remove report section, share-report action, and report-specific content from this screen.
4. Refine both light and dark semantic theme roles without changing app-wide brand behavior.
5. Add purposeful, interruptible motion and accessibility semantics; keep 48dp targets.
Expected: UI tests and lint pass; both theme previews compile.

## Task 6 — Integration verification and APK
1. Run Cloudflare Worker tests and Android unit tests/lint/build through CI.
2. Inspect workflow results and build artifact from the exact branch head.
3. Download and verify APK ZIP integrity, APK package signature type, file size, and SHA-256.
4. Report any physical-device visual checks that remain outstanding.
Expected: successful CI and a verified debug APK; no merge or production deployment.
