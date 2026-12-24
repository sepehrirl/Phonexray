# PhoneXray Legal & Compliance Readiness Roadmap

**Created:** 2026-12-24  
**Updated:** 2026-12-24

This roadmap tracks evidence and work items. It does not imply that a license, certification, registration or legal approval has already been granted.

## Phase 1 — Repository baseline

- [x] Record the existing MIT source-code license boundary.
- [x] Record known third-party notices and the Estedad OFL 1.1 license.
- [x] Preserve the current preliminary dependency-license inventory and its limitations.
- [x] Document the current app/AI data flow and privacy policy.
- [x] Document observed security controls and known gaps.

## Phase 2 — Software supply-chain automation

- [x] Add CycloneDX Gradle plugin for Android release runtime and build-plugin dependency SBOMs.
- [x] Add CycloneDX npm SBOM generation for the resolved Cloudflare Worker dependency tree.
- [x] Add automated SBOM structure checks and artifact retention in GitHub Actions.
- [x] Add CodeQL security analysis for Java/Kotlin and JavaScript/TypeScript.
- [x] Add GitHub Dependency Review for pull requests.
- [x] Configure Dependabot updates for Gradle, npm and GitHub Actions.
- [ ] Run the new workflows on GitHub and resolve any compatibility or findings before merge.
- [ ] Review generated SBOM contents and confirm the Android release graph and Worker installed tree are represented as intended.
- [ ] Triage every CodeQL and dependency advisory finding; record accepted risk with rationale and expiry.
- [ ] Generate SPDX output as an additional interchange format after validating the CycloneDX baseline.

## Phase 3 — Privacy and security verification

- [ ] Perform a source-backed network-flow review of the Android app.
- [ ] Verify AI consent defaults, user controls and the exact fields sent.
- [ ] Review Cloudflare account-level logs, retention, AI terms, subprocessors and regional processing.
- [ ] Verify edge-level rate limiting and abuse controls.
- [ ] Review local data deletion, exported PDF handling and Android backup behavior.
- [ ] Conduct an independent security review / penetration test appropriate to the app's scope.
- [ ] Prepare a vulnerability-response register and remediation evidence.

## Phase 4 — Store and public transparency

- [ ] Publish the privacy policy at a stable public URL and link it from the store listing.
- [ ] Ensure store privacy/data-safety declarations match the actual app and Worker behavior.
- [ ] Provide accessible in-app links to privacy, licenses, contact and vulnerability reporting.
- [ ] Review age rating, target audience and applicable local consumer/privacy requirements.
- [ ] Prepare a release-specific third-party notices bundle.

## Phase 5 — Optional external assurance

- [ ] Evaluate whether an independent security review is proportionate.
- [ ] Evaluate ISO/IEC 27001 or SOC 2 only if organizational scope, operating controls and budget justify them.
- [ ] Do not claim certification until an accredited/authorized assessment has actually been completed and the certificate/report is valid.
- [ ] Consider trademark registration only after a jurisdiction-specific clearance search and legal review.

## Release protection

All work in this roadmap is automation and evidence preparation on a separate development branch. Do not alter, rebuild, replace, merge into or resubmit the Myket-submitted 1.0.0 artifact while its review is pending. Any future release change requires a separate, explicitly approved release process.
