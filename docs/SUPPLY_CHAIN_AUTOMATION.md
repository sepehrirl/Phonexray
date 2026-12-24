# PhoneXray Supply-chain Automation

**Status:** Implemented on the `security/sbom-dependency-scanning` branch; pending CI verification and review.

## SBOM generation

The GitHub Actions workflow `.github/workflows/software-sbom.yml` generates:

- An aggregate CycloneDX SBOM for the Gradle build.
- A direct SBOM for the Android application, scoped to `releaseRuntimeClasspath`.
- A root build-environment SBOM that includes Gradle build/plugin dependencies.
- A CycloneDX SBOM for the resolved Cloudflare Worker npm dependency tree.

The workflow also converts each CycloneDX document into SPDX 3.0.1 JSON-LD and validates the expected document structure before uploading both formats as a 30-day artifact named `PhoneXray-CycloneDX-SPDX-SBOM`.

SPDX exports are generated from the CycloneDX documents, not independently from the source dependency managers. Format conversion can lose information, so CycloneDX remains the primary detailed inventory and SPDX is provided as an interoperability export. The conversion utility is pinned to `@cdxgen/cdxgen@13.11.0`.

The Android SBOM uses resolved Gradle dependency graphs. The Worker SBOM is based on the dependency tree installed during CI. The Worker repository currently has no committed npm lockfile, so its dependency resolution is not yet reproducible across time. The CI-generated SBOM records the exact tree resolved for that run; it must not be presented as a lockfile-backed reproducible build.

## Vulnerability and update monitoring

- `.github/workflows/codeql.yml` analyzes Java/Kotlin and JavaScript/TypeScript in separate jobs. Java/Kotlin uses a traced Gradle build; JavaScript/TypeScript uses source-based extraction.
- `.github/workflows/dependency-review.yml` reviews dependency changes in pull requests and fails on high or critical severity advisories.
- `.github/dependabot.yml` schedules weekly update checks for Gradle, npm and GitHub Actions.
- The SBOM workflow runs weekly and on dependency-related pull requests/pushes. Its OSV-Scanner job downloads the generated SBOM artifact and checks CycloneDX and SPDX Package URLs against the OSV vulnerability database. Results are uploaded to GitHub code scanning as SARIF.

**OSV enforcement mode:** The first integration is informational (`fail-on-vuln: false)). This allows maintainers to review and triage pre-existing findings without unexpectedly blocking unrelated pull requests. After establishing and reviewing the baseline, the project can consider a stricter merge gate. A clean scan is not proof that software has no vulnerabilities; it means no matching known advisories were reported for the scanned package identifiers at that time.

**Repository prerequisite:** GitHub Dependency Review requires the repository Dependency Graph feature to be enabled. It is now enabled and the Dependency Review check passed on the SPDX branch's latest verification run.

These systems identify known advisories and code patterns; they do not prove that the application is secure. Findings require human triage and remediation.

## Artifact scope

The SBOM workflow does not build, sign, publish or replace the Android application. It produces dependency inventory documents and vulnerability scan results only. No submitted Myket APK is modified by this workflow.

## Remaining work

- [ ] Verify all workflows pass, including the OSV reusable workflow, on GitHub Actions.
- [ ] Inspect SBOM component counts, metadata, Package URL coverage and dependency relationships in both formats.
- [ ] Repair and commit a valid npm lockfile before claiming reproducible Worker dependency resolution.
- [ ] Triage any OSV, CodeQL and Dependency Review findings.
- [ ] Evaluate signed provenance/attestation separately.
- [ ] Update the main compliance roadmap after this automation PR is accepted.
