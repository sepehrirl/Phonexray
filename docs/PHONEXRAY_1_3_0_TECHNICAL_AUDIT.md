# PhoneXray 1.3.0 — Phase 1 Technical Audit

Date: 2026-12-28
Audited baseline: `main` at `a8d137c613227c5a2df882b9adf4604db6fbf9c3`
Working branch: `release/1.3.0` (created from the audited baseline)
Scope: static repository/code review and inspection of GitHub checks. No application source files were changed in this phase.

## Executive summary

The 1.2.0 baseline is a feature-rich native Kotlin/Jetpack Compose application with local diagnostics, reports/history, Device Health, widgets, notifications, and an optional online AI assistant. The latest main commit has four successful GitHub check runs (build, release-candidate, release, and full-history secret scan).

The strongest foundation is the evidence-aware diagnostics model: readings can represent unavailable/restricted values instead of fabricating hardware data, and Device Health tracks coverage, confidence, and scoring algorithm version.

The largest maintainability risk is UI concentration: `PhoneXrayApp.kt` is approximately 156 KB, while the AI and Device Health screens are also substantial. The most important data-integrity risk is Room schema evolution: the Device Health database currently has `exportSchema = false` and no registered migrations. This should be addressed before adding persistent features or changing its schema.

## Repository baseline

- App module: one Android application module.
- Language/UI: Kotlin 2.0.21, Jetpack Compose, Material 3.
- Android Gradle Plugin: 8.9.2.
- Compile/target SDK: 35; minimum SDK: 26.
- JDK target: 17; CI Gradle: 8.11.1.
- Source inventory at baseline: 53 main Kotlin files and 24 unit-test Kotlin files.
- Main UI hotspots by file size:
  - `PhoneXrayApp.kt`: ~156 KB.
  - `PhoneXrayAiScreen.kt`: ~50 KB.
  - `DeviceHealthScreen.kt`: ~27 KB.
- No `app/src/androidTest` suite was present in the inspected repository tree; current automated test coverage is unit-test oriented.
- Android manifest declares INTERNET, ACCESS_NETWORK_STATE, and POST_NOTIFICATIONS. App backup is disabled. FileProvider is non-exported. Main activity uses `adjustResize`.

## What is working well

1. **Truthful diagnostics model** — readings carry status/source/confidence/capture time and the project documents Android hardware API limitations.
2. **Health scoring transparency** — weighted scoring excludes unassessable categories, exposes coverage/confidence, and stores an algorithm version.
3. **AI request protection** — message count, message length, history, context and UTF-8 request-body budgets are bounded; request-budget behavior has unit tests.
4. **Privacy boundaries** — core diagnostics and saved reports are local; AI is optional and network-backed; the manifest permission surface is small.
5. **Release hygiene** — version metadata is centralized; release signing is environment-driven; CI verifies declared and merged permissions and creates unsigned candidates separately from signed releases.
6. **Automated baseline checks** — all four check runs on the 1.2.0 baseline completed successfully.

## Findings and risk register

### P1 — Room schema evolution is not release-ready

Evidence: `DeviceHealthHistoryDatabase.kt` declares database version 1 with `exportSchema = false`; its builder does not register migrations. The same file owns persisted health assessments and category rows.

Risk: future schema changes can become difficult to validate and migration regressions can affect users' saved health history. Room's default behavior does not provide an intentional migration path for a changed schema.

Recommended action:
- Enable schema export and commit schema snapshots.
- Add explicit migration objects for every schema change.
- Add migration tests using Room migration testing support.
- Define a data-retention and backup/restore policy for local history before introducing more persisted records.

### P1 — Main UI composition is too concentrated

Evidence: `PhoneXrayApp.kt` is approximately 156 KB and combines navigation, screen composition, state collection, dialogs, animation and shared visual components.

Risk: unrelated changes can collide, regress navigation/state behavior, and make reviews or targeted UI tests harder.

Recommended action:
- Keep the existing visual design and behavior; do not redesign as part of the refactor.
- Extract navigation/shell, top-level dialogs, bottom navigation, and individual feature destinations into focused files.
- Move reusable UI elements into components.
- Keep state ownership explicit and avoid introducing duplicate ViewModels.
- Add navigation/state regression tests before moving behavior.

### P1 — No instrumented/device UI test suite was found

Evidence: the inspected tree contains 24 unit-test Kotlin files but no `app/src/androidTest` directory.

Risk: unit tests cannot validate actual IME resizing, notification permission prompts, widget rendering, PDF/share flows, accessibility semantics, or OEM-specific Android behavior.

Recommended action:
- Add a small, stable Compose instrumentation suite for navigation, critical settings/consent flows, and Device Health.
- Add a documented physical-device matrix for Galaxy A15 and at least one second OEM/API level.
- Keep hardware-dependent checks manual where Android APIs or device hardware make deterministic automation unsuitable.

### P2 — Diagnostics collection needs explicit latency and failure isolation review

Evidence: `AdvancedDiagnosticsRepository.collect()` performs multiple sysfs/file reads and collects camera, network, battery, storage, CPU and GPU information in one synchronous collection method.

Risk: slow or blocked vendor/sysfs reads can delay refreshes or make one subsystem failure affect unrelated diagnostic groups if exception boundaries are not sufficiently isolated.

Recommended action:
- Profile collection on low/mid-range devices.
- Give each diagnostic group a bounded execution path and independent failure status.
- Avoid doing filesystem/device probing on the main thread.
- Add tests for unreadable/missing sysfs nodes, malformed values, and partial collection failures.

### P2 — AI service is a fixed remote dependency

Evidence: `PhoneXrayAiRepository.kt` contains a fixed Cloudflare Worker base URL and performs online status/request calls.

Risk: service outage, endpoint migration, rate limiting, or response contract changes can affect AI availability independently of offline diagnostics.

Recommended action:
- Keep AI explicitly optional and ensure every failure path returns a clear Persian/English state.
- Add contract tests for malformed responses, HTTP errors, timeouts, oversized responses and service fallback behavior.
- Keep request payload minimization and consent rules covered by tests.
- Do not make core diagnostic features depend on AI availability.

### P2 — Release validation is stronger in CI than in real-device coverage

Evidence: CI runs unit tests, lint, debug assembly, release-candidate assembly, and manifest checks. The release checklist explicitly reserves install/update, accessibility, localization, PDF, widget, and AI consent validation for real devices.

Risk: a green CI result does not prove OEM-specific runtime behavior or store readiness.

Recommended action:
- Preserve the physical-device checklist as a required release gate.
- Record device model, Android version, build SHA and APK SHA-256 for each manual test.
- Verify both clean install and upgrade from the previous public release.

### P3 — Build dependency and SDK upgrades should be deliberate

Evidence: app dependencies and plugin versions are pinned in Gradle build files; target/compile SDK are currently 35.

Risk: routine upgrades can introduce behavior changes in Compose, Android platform edge-to-edge handling, Room, or dependency tooling.

Recommended action:
- Add a dependency update review cadence and changelog notes.
- Upgrade one major platform layer at a time with CI and device regression coverage.
- Review current target-SDK requirements immediately before the next Myket submission rather than assuming the existing value remains sufficient.

## Priority plan for Phase 2

1. **Persistence safety:** Room schema export, migration plan, and migration tests.
2. **UI modularity:** split `PhoneXrayApp.kt` without visual or behavior changes.
3. **Diagnostics reliability:** isolate slow/failing collectors and test partial results.
4. **Device validation:** add critical Compose instrumentation tests and preserve manual OEM checks.
5. **AI resilience:** test worker contract/error/timeout behavior and consent boundaries.
6. **Release gate:** define a reproducible test matrix and artifact identity checklist.

## Explicit non-goals for Phase 1

- No changes to `main` or the submitted 1.2.0 source.
- No version bump to 1.3.0 yet.
- No APK build or store submission.
- No feature implementation.
- No claim that physical-device tests were performed.

## Validation status

- Static source/tree review: completed.
- Latest main commit checks: 4/4 successful.
- Local Gradle execution in this audit environment: not performed.
- Physical-device validation: not performed.
- Audit report committed only to `release/1.3.0`.
