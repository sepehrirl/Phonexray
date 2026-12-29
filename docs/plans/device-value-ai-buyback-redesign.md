# Device Value — AI Buyback Redesign

## User goal
Make the PhoneXray "گوشیم چند؟" feature feel like a focused, premium price-checking experience. The market lookup is the primary task. The used-phone flow should guide the owner through short, one-at-a-time questions and return a transparent estimated reseller buyback range. Remove the in-section report feature entirely.

## Scope
- Keep the exact-variant Iranian new-market lookup and seller links intact.
- Redesign the screen hierarchy around the live market price.
- Replace the old four-field used-condition picker with a guided, branching assessment.
- Use AI to interpret the answers and explain the factors that affect the estimate.
- Return a clearly labelled estimated buyback range only when the inputs and market basis are adequate. Never present an estimate as a guaranteed dealer offer.
- Remove report UI, share-report actions, and report-only explanatory content from this feature.
- Define and use semantic light and dark color roles; preserve system theme, Persian RTL, English LTR, Estedad, and brand green.
- Use native Compose/Material 3 APIs already in the pinned dependency stack; do not add third-party UI dependencies or upgrade Compose.

## User experience
### Market price
- Show exact device model and RAM/storage variant.
- Put the primary market price and its freshness/source confidence first.
- Show a single value when only one verified listing exists; never fabricate a range.
- Show listing count, source count, last observed time, and individual seller offers beneath the hero.
- Keep loading, unavailable, stale, and error states explicit.

### Used-phone assessment
- Present a clear "ارزیابی قیمت خرید گوشی شما" entry point.
- Ask one question per step with visible progress, clear choices, back/edit support, and contextual follow-up questions.
- Cover battery, screen, body, core functionality, repair/liquid history, and included accessories/box.
- Use answers to build a structured assessment request. The AI may explain condition and risk factors, but numeric prices must be grounded in the live market basis and a deterministic, documented estimate policy.
- Display the result as an estimated reseller buyback range, with confidence and a breakdown of the strongest price factors.
- If exact market basis or essential answers are missing, explain why a reliable estimate cannot be produced instead of making up a number.
- State clearly that the estimate is not a binding offer and that in-person inspection can change it.

## Visual direction
- Native Material 3 Expressive, technical and trustworthy rather than a generic dashboard.
- Clear hierarchy: market price hero > seller evidence > used-device valuation entry point.
- Restrained PhoneXray green accent; neutral tonal surfaces; distinct semantic warning/error/success states.
- Purposeful, short transitions for question changes, progress, result reveal, and expandable evidence.
- 48dp minimum targets, TalkBack semantics, WCAG AA text contrast, dynamic font scaling, compact-phone-first layout.
- Validate both light and dark themes, Persian RTL, English LTR, and larger text.

## Non-goals
- Do not change market provider matching, filters, seller URLs, consent policy, permissions, or unrelated PhoneXray screens.
- Do not claim a verified used-device market quote when the provider data only contains new listings.
- Do not merge to release/1.3.0 or main, deploy the Worker, or publish a release.

## Acceptance criteria
1. The market price is the first and strongest visual element.
2. Exact RAM/storage variant and evidence freshness remain visible.
3. The used assessment is a short step-by-step flow, with adaptive follow-up where relevant.
4. Any numeric buyback estimate is explicitly heuristic unless supported by verified used comparable listings; its basis and confidence are visible.
5. The report section and report/share-report actions are absent from this screen.
6. Both themes are deliberately tuned and use Material color roles.
7. UI behavior has tests; Worker request validation and valuation rules have tests.
8. Android CI, Worker tests, lint, and debug APK build pass.
9. A debug APK is delivered with SHA-256 and a clear statement that it is not Myket-signed.
