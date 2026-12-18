# PhoneXray UI Quality and Myket Readiness Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refine PhoneXray into a coherent, accessible native Android diagnostics app and close verifiable Myket-readiness gaps without changing diagnostic truth or behavior.

**Architecture:** Keep the existing Kotlin + Jetpack Compose MVVM/UDF app. Introduce only lightweight app-owned design tokens/components, then refine screens in small commits while preserving ViewModel and data-layer behavior. Use CI as the build gate and real-device validation as the visual/release gate.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, Gradle, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-18-phonexray-quality-design.md`

## Global Constraints

- Package ID remains `com.sepehrirl.phonexray`.
- minSdk 26; compileSdk 35; targetSdk 35; JDK 17.
- Preserve offline-first behavior and the no-sensitive-permission baseline.
- Do not add third-party UI dependencies without explicit approval.
- Do not fabricate or overstate hardware, battery, thermal, or system readings.
- Keep Persian RTL and English LTR behavior.
- Never commit signing keys, passwords, or other secrets.

## Review Focus

- Narrow screens and larger system font sizes must not clip values or controls.
- Long translated labels must wrap without overlapping status/value content.
- Sensor sampling must stop when the Sensor Lab leaves composition.
- Unsupported/restricted diagnostics must remain visibly distinct from errors and available readings.
- Report save/delete/export flows must retain their current behavior and communicate failures accurately.

---

### Task 1: Establish reusable visual foundations

**Files:**
- Create: `app/src/main/java/com/sepehrirl/phonexray/ui/theme/PhoneXrayTokens.kt`
- Create: `app/src/main/java/com/sepehrirl/phonexray/ui/components/DiagnosticSection.kt`
- Modify: `app/src/main/java/com/sepehrirl/phonexray/ui/PhoneXrayApp.kt`
- Test: existing unit tests and CI checks; add tests only for extracted pure formatting/state logic.

**Interfaces:**
- Tokens expose semantic colors and spacing/shape values without changing domain logic.
- Shared components accept localized text, content, and status values; they do not read ViewModels or collect flows.

- [ ] Review current theme and component usage; record existing colors and repeated patterns.
- [ ] Add or update focused tests first for any extracted status/formatting behavior.
- [ ] Implement semantic tokens and a small reusable section/header/status component set.
- [ ] Replace only duplicated presentation code; keep screen behavior unchanged.
- [ ] Run unit tests, Android Lint, and debug assembly through CI.
- [ ] Commit the foundation independently.

### Task 2: Refine core diagnostic screens

**Files:**
- Modify: `app/src/main/java/com/sepehrirl/phonexray/ui/PhoneXrayApp.kt`
- Modify only if required: focused UI component files created in Task 1.

**Interfaces:**
- Keep existing screen function inputs and callback behavior.
- Sensor sampling lifecycle remains owned by the existing screen effect.

- [ ] Refine Sensor Lab hierarchy, search, sensor rows, sampling controls, and unavailable/empty states.
- [ ] Refine Display Diagnostics grouping and value/unit presentation.
- [ ] Refine Battery & Thermal hierarchy and status explanations without introducing battery-health estimates.
- [ ] Refine Hardware and System details using progressive disclosure for long technical identifiers.
- [ ] Refine More Tools, Reports, and Settings with consistent section structure and clear destructive-action treatment.
- [ ] Preserve Persian and English copy, report history, PDF export, and settings persistence.
- [ ] Run CI after each independently reviewable group and commit in small units.

### Task 3: Accessibility and state hardening

**Files:**
- Modify: relevant Compose UI files.
- Create/modify: Compose UI tests if the existing test setup supports them.
- Modify: `docs/UI_DESIGN_SKILLS.md`.

**Interfaces:**
- Keep existing app state and ViewModel contracts.
- Add semantics at the UI boundary only.

- [ ] Audit icon-only controls, clickable cards, selected navigation, status labels, and search semantics.
- [ ] Ensure custom interactive surfaces expose appropriate role, name, and state.
- [ ] Verify minimum practical touch targets and non-color status communication.
- [ ] Review long Persian/English strings, font scaling, and RTL layout.
- [ ] Add or update tests for navigation and key screen states where stable Compose test APIs are available.
- [ ] Record any checks that cannot be completed without a physical device.

### Task 4: Myket release audit and listing preparation

**Files:**
- Modify: `docs/MYKET_RELEASE_AUDIT.md`
- Create: `docs/MYKET_STORE_LISTING_FA.md`
- Create: `docs/MYKET_STORE_LISTING_EN.md`

**Interfaces:**
- Listing text must describe only implemented features.
- Store screenshots must be genuine captures from the final app build, not fabricated mockups.

- [ ] Reconcile privacy-policy statements with the final manifest and app behavior.
- [ ] Verify package ID, version metadata, target SDK, and declared permissions.
- [ ] Prepare accurate Persian/English titles, short/full descriptions, and release notes.
- [ ] Record the remaining signed-release, keystore, real-device, screenshot, and developer-panel tasks.
- [ ] Do not mark the app Myket-ready until release signing and physical-device checks are complete.

## Final verification

- [ ] Latest CI run passes unit tests, Android Lint, and debug APK assembly.
- [ ] Inspect the produced artifact metadata and confirm it is a debug artifact, not a release package.
- [ ] Verify no new permissions, secrets, or unapproved dependencies were introduced.
- [ ] Review the final diff against the design spec.
- [ ] Record real-device checks as pending until they are actually performed.
