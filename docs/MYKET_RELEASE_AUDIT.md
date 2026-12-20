# Myket Release Compliance Audit

Audit date: 2026-12-19  
Repository: https://github.com/sepehrirl/Phonexray

This is an engineering readiness checklist based on the official Myket developer knowledge base. It is not a guarantee of acceptance; Myket's review team makes the final decision.

## Official Myket references

- [Publishing rules index](https://myket.ir/kb/)
- [Content policy](https://myket.ir/kb/pages/content-fa/)
- [App quality](https://myket.ir/kb/pages/app-quality-fa/)
- [App performance](https://myket.ir/kb/pages/app-performance-fa/)
- [Privacy, security and access](https://myket.ir/kb/pages/privacy-security-access-info-fa/)
- [App permissions](https://myket.ir/kb/pages/permissions/)
- [App page details](https://myket.ir/kb/pages/app-page-details-fa/)
- [Deceptive behavior and inconsistent information](https://myket.ir/kb/pages/deceptive-behavior-and-inconsistent-info-fa/)
- [Package name selection](https://myket.ir/kb/pages/select-package-name/)
- [Screenshot guidance](https://myket.ir/kb/pages/choose-screenshots-for-your-app/)
- [Icon guidance](https://myket.ir/kb/pages/choose-icon-for-your-app/)
- [Step-by-step publishing guide](https://myket.ir/kb/pages/app-release/)
- [Required target SDK announcement](https://myket.ir/kb/pages/target-sdk-34/)

## Current engineering status

| Requirement | Current status | Evidence / next action |
|---|---|---|
| Package identifier | Set | `com.sepehrirl.phonexray`; do not change after listing creation |
| Target SDK | Meets published floor | Target SDK 35; Myket's published notice requires at least API 34 for new releases from 1405-08-01 |
| Minimum Android version | Set | minSdk 26 |
| Permissions | INTERNET and ACCESS_NETWORK_STATE declared | Required for connectivity checks and online AI; no broad sensitive permissions observed in the source manifest. Re-audit the merged release manifest |
| Privacy policy and AI notice | Updated in source | Bilingual policy includes transient IP rate-limit processing; AI screen discloses Cloudflare message transmission and clearly labels optional device-summary sharing. Physical review still required |
| Local diagnostics and storage | Implemented for core features | Diagnostics, preferences and report history are local; PDF sharing is user-initiated. The optional AI assistant is online and sends submitted chat messages to the Cloudflare Worker; a minimized device summary is sent only after explicit user opt-in |
| Diagnostics accuracy | Designed to avoid fabricated values | Unavailable/restricted readings are labelled; limitations are explained in the UI |
| Main app features | Implemented in source | Device overview, sensors, display, battery, hardware, system, report, history and settings |
| Persian and English UI | Source audit and typography pass updated; device verification pending | Main-screen and AI-screen explicit small text styles were raised; shared diagnostic headers were enlarged; AI toolbar icon buttons use 48dp. Verify all screens, clipping, system font scaling, PDF and TalkBack on physical devices |
| Accessibility | Source-level review completed; TalkBack verification pending | Diagnostic headings and cards expose semantics; selectable controls and sensor cards expose roles/state; verify reading order, labels, focus and touch targets with TalkBack on physical devices |
| Automated quality checks | In progress | Unit tests, Android Lint, debug APK assembly, source-manifest checks and merged-manifest privacy/provider checks are part of CI; verify the latest workflow run |
| APK upload format | Required by current publishing guide | Myket's step-by-step guide describes uploading an APK |
| Release signing | GitHub signed-release workflow and repository secrets are configured | Verify the exact latest release artifact, package/version metadata and APK signature before uploading; never commit keystore/passwords |
| Real-device testing | Not yet verified | Test install, launch, every navigation item, refresh, sensor sampling, history, PDF share, settings and back navigation on physical devices |
| Store screenshots | Not ready | Myket requires at least 3 genuine screenshots taken directly from the app; capture them from the final release build |
| Store icon asset | Launcher icon exists in source; store asset not confirmed | Verify/export a high-resolution square store icon matching the final APK icon and Myket's current asset specifications |
| Store metadata | Not ready | Prepare Persian and English title/descriptions, category, developer contact, version notes and pricing |
| Developer account / review | Not completed | Complete through the official Myket developer panel; final acceptance is decided by Myket |

## Release-blocking checklist

- [ ] Latest CI run passes unit tests, Android Lint, debug APK assembly and artifact upload.
- [ ] Test the app on the target Samsung Galaxy A15 and at least one other Android device/version.
- [ ] Fix every crash, frozen screen, dead control, misleading message and incomplete loading state.
- [ ] Verify all Persian and English screens, including dialogs, empty states, errors, PDF text and TalkBack labels.
- [x] Align the in-app policy, AI-screen notice, README and store listing with online AI, optional device-context sharing and transient IP rate limiting.
- [ ] Verify wording against the final deployed Worker and Cloudflare's current terms.
- [ ] Generate a signed **release APK** with a keystore stored outside GitHub source control.
- [ ] Verify package ID, versionCode/versionName and release signature.
- [ ] Capture at least three genuine in-app screenshots from the final build.
- [ ] Prepare the square store icon and accurate Persian/English listing text.
- [ ] Submit through the Myket developer panel and address any reviewer feedback.

## Accuracy and non-misrepresentation notes

PhoneXray is a diagnostic viewer for information exposed by Android public APIs. It does not physically X-ray a phone, does not claim to inspect private data from other apps, and cannot reliably identify every chipset/GPU or estimate true battery lifespan on every device. Listing copy, screenshots and promotional materials must preserve these limitations and must not imply unsupported capabilities.


## Online AI disclosure (added 2026-12-19)

The app is not fully offline. Core diagnostics, preferences, and saved reports are processed/stored locally. The optional AI assistant requires internet access; user-submitted chat messages are sent to the PhoneXray Cloudflare Worker for inference. The AI screen now explains this before chat use. A minimized device summary is attached only after the user explicitly enables the clearly named, off-by-default device-summary option. The Worker temporarily uses request IP metadata as an in-memory rate-limit key; the app database does not store it. The Worker does not store conversations in the app database or log prompt contents in application logs, but this statement does not make claims about Cloudflare's separate service-level data handling. Keep the public privacy policy, AI notice, README and Myket listing aligned with the deployed implementation.

## Dependency-license audit evidence (2026-12-20)

The resolved report from CI run 50558185223 is summarized in [DEPENDENCY_LICENSE_INVENTORY.md](../DEPENDENCY_LICENSE_INVENTORY.md). It contains 117 Android release-runtime artifacts and 146 Worker toolchain packages, with no missing license name/URL metadata in the Android graph or missing license metadata in the Worker graph. The audit found LGPL-3.0-or-later entries in Wrangler tooling and an empty Android imported-module list; Gradle plugin transitives and dual/multi-license texts still require manual review. The generated npm lockfile is currently retained as a CI artifact, not committed to this branch.

The dependency audit workflow currently uses `npm install` because a CI attempt to switch to `npm ci` exposed an out-of-sync generated lockfile (`@types/node` and `undici-types` versions). It still fails when package license metadata is missing; a reviewed, committed lockfile and clean `npm ci` run remain required before calling the Worker toolchain reproducible.

The first run of the new metadata-validation step exposed a workflow path bug: the Python check runs from the Worker directory, so the Android report path must be resolved as `../../app/build/...`. This has been corrected; rerun the audit before treating the validation gate as green.

The subsequent audit run confirmed the Android report path fix and exposed one more relative-path issue for the Worker JSON check (the step already runs inside `cloudflare/phone-xray-ai`). The check now reads `worker-all-licenses.json` relative to that working directory. GitHub Actions run 50629947045 completed successfully, generated all reports, and passed the missing-license-metadata checks.
