# PhoneXray quality and Myket-readiness design

Date: 2026-12-18

## Intent

Turn PhoneXray into a polished, trustworthy native Android diagnostics app that is pleasant to use on compact phones, readable in Persian RTL and English LTR, and technically prepared for Myket review. Visual polish must never imply a diagnostic capability Android does not expose.

## Goals

- Establish a coherent Material 3 visual system for colors, typography, spacing, shapes, and diagnostic states.
- Bring Sensor Lab, Display, Battery, More Tools, Reports, Hardware, System, and Settings into the same visual language as the improved Overview.
- Make loading, empty, unavailable, restricted, error, refreshing, and success states clear and recoverable.
- Improve TalkBack semantics, touch targets, text scaling, RTL/LTR behavior, and small-screen resilience.
- Preserve existing diagnostic logic, offline-first behavior, no-root design, and no-permission baseline.
- Verify with CI and, when available, a real-device pass before store screenshots or release claims.

## Non-goals

- No new diagnostic claims or fabricated values.
- No backend, account system, analytics, ads, or unnecessary permissions.
- No migration away from Kotlin + Jetpack Compose.
- No dependency upgrades solely for visual effects.
- No signing secrets or keystore files committed to the repository.

## Constraints

- Package: com.sepehrirl.phonexray
- minSdk 26; compileSdk 35; targetSdk 35; JDK 17.
- Preserve the existing Room/DataStore local data behavior and PDF sharing.
- Keep Material 3 APIs compatible with the existing Compose BOM.
- Keep debug builds distinct from signed release builds.

## Approaches considered

1. **Native Material 3 refinement (recommended):** create reusable semantic tokens and a small set of app-owned components, then refine each screen in place. Lowest risk, preserves native behavior and current dependencies.
2. **Large visual rewrite with new UI libraries:** potentially faster to produce dramatic effects, but increases dependency, regression, accessibility, and review risk.
3. **Web-style custom UI inside Android:** rejected because it weakens native accessibility, navigation, and platform consistency.

Chosen approach: native Material 3 refinement, because PhoneXray is already Kotlin + Compose and Myket readiness favors predictable behavior, reliability, and low permission footprint over decorative complexity.

## Design direction

- Near-black/charcoal foundation, muted green as a deliberate accent, neutral secondary text, and semantic status colors.
- One strong identity moment per screen; avoid turning every row into a card.
- Use hierarchy, spacing, typography, and dividers before adding containers or gradients.
- Diagnostic values remain visually paired with units, source, and availability status.
- No status is communicated by color alone.
- Preserve a compact phone-first layout; improve larger windows without breaking the A15-class viewport.
- Use motion only for meaningful state changes and respect reduced-motion settings.

## Acceptance criteria

- All existing screens share consistent visual tokens and component behavior.
- No diagnostic source, value, status, permission behavior, or persistence behavior is silently changed.
- Persian RTL and English LTR are readable; long labels and large text do not clip on narrow screens.
- Interactive controls have accessible names/roles/states and practical touch targets.
- Data surfaces have appropriate loading, empty, unavailable, and error states with a recovery path.
- Unit tests, Android Lint, and debug APK assembly pass in CI.
- A real-device visual and functional check is recorded before release screenshots are called final.
- Myket listing claims match actual app behavior and limitations.

## Myket release boundary

This design improves engineering readiness but does not guarantee acceptance. Release still requires a signed release APK, final manifest/privacy reconciliation, real-device testing, genuine screenshots, accurate listing metadata, and completion of the developer-panel submission. The Myket review team makes the final decision.
