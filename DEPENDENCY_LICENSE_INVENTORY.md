# Dependency license inventory (preliminary)

Last reviewed: 2026-12-19

This is a source-declared dependency inventory based on `app/build.gradle.kts` and the Cloudflare Worker package manifest. It is **not yet a complete transitive license report**. Versions inherited from BOMs or Gradle plugin management, and all transitive artifacts, must be resolved from the actual release dependency graph before making a complete redistribution statement.

An automated audit workflow now resolves the Android `releaseRuntimeClasspath`, scans Gradle build-script/plugin dependencies, creates JSON/HTML license reports, resolves the Worker npm graph, and runs a license metadata scan. See `.github/workflows/dependency-license-audit.yml`. The report remains preliminary until the latest workflow completes, generated outputs are reviewed for unknown/custom licenses, and the npm lockfile is checked in for reproducibility.

## Android application — direct dependencies

| Dependency | Declared version | Scope | Expected upstream license | Verification status |
|---|---:|---|---|---|
| AndroidX Core KTX | 1.15.0 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Activity Compose | 1.10.1 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Lifecycle Runtime KTX | 2.8.7 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Lifecycle Runtime Compose | 2.8.7 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Lifecycle ViewModel Compose | 2.8.7 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Navigation Compose | 2.8.8 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| Jetpack Compose UI, UI tooling preview, Material 3, Material icons extended | Compose BOM 2025.02.00 | implementation | Apache-2.0 | Resolve BOM-managed versions and verify |
| AndroidX DataStore Preferences | 1.1.3 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Room Runtime and KTX | 2.6.1 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Room Compiler | 2.6.1 | KSP | Apache-2.0 | Verify artifact POM/license on resolved graph |
| Kotlinx Coroutines Android | 1.10.1 | implementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| JUnit | 4.13.2 | testImplementation | EPL-1.0 | Verify bundled license notice |
| Kotlinx Coroutines Test | 1.10.1 | testImplementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Test Ext JUnit | 1.2.1 | androidTestImplementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Espresso Core | 3.6.1 | androidTestImplementation | Apache-2.0 | Verify artifact POM/license on resolved graph |
| AndroidX Compose UI Test JUnit4 | Compose BOM 2025.02.00 | androidTestImplementation | Apache-2.0 | Resolve BOM-managed version and verify |

## Android build plugins

The module applies Android Gradle Plugin, Kotlin Android, Kotlin Compose compiler, and KSP plugins. Their versions are managed outside this module (root build configuration / settings / version catalog). Resolve the actual plugin versions and include their licenses and transitive dependencies in the final report.

## Cloudflare Worker

The Worker uses TypeScript and Wrangler tooling. Resolve `cloudflare/phone-xray-ai/package.json` and its lockfile to inventory exact production and development dependencies. Include licenses for all transitive npm packages in a generated report.

## Existing bundled assets and notices

- Estedad variable font: SIL Open Font License 1.1; full notice at `app/src/main/assets/fonts/OFL-Estedad.txt`.
- Android UI engineering skill materials: MIT; upstream notice retained in `.github/skills/android-ui-engineering/LICENSE`.
- Modern Jetpack Compose skill materials: MIT; upstream notice retained in `.github/skills/modern-jetpack-compose/LICENSE`.
- PhoneXray name, logo, and original screenshots are project branding/assets and are not granted under the source-code MIT license; see `THIRD_PARTY_NOTICES.md`.

## Required completion before claiming a complete inventory

- [ ] Resolve all Android release runtime dependencies, including BOM-managed artifacts.
- [ ] Resolve all Android build plugins and plugin transitives.
- [ ] Resolve Worker production and development npm dependencies from the lockfile.
- [ ] Generate machine-readable and human-readable license reports from the resolved dependency graphs.
- [ ] Manually inspect artifacts with missing, custom, dual, or incompatible license metadata.
- [ ] Include required NOTICE/copyright texts for redistributed binaries and source archives.
- [ ] Re-run the report after dependency or plugin upgrades.

Do not describe this preliminary file as a complete SBOM or a complete dependency-license audit.
