# PhoneXray Supply-chain Automation

**Status:** Implemented across the stacked security pull requests; final GitHub Actions verification is pending.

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

**OSV enforcement mode:** The first integration is informational (`fail-on-vuln: false`). This allows maintainers to review and triage pre-existing findings without unexpectedly blocking unrelated pull requests. After establishing and reviewing the baseline, the project can consider a stricter merge gate. A clean scan is not proof that software has no vulnerabilities; it means no matching known advisories were reported for the scanned package identifiers at that time.

**Repository prerequisite:** GitHub Dependency Review requires the repository Dependency Graph feature to be enabled. It is now enabled and the Dependency Review check passed on the SPDX branch's latest verification run.

These systems identify known advisories and code patterns; they do not prove that the application is secure. Findings require human triage and remediation.

## Artifact provenance attestations

After validating the generated CycloneDX and SPDX documents, the workflow uses GitHub's `actions/attest` action to create signed provenance attestations for the SBOM files themselves. The attestation records verifiable provenance for each SBOM file digest and links it to the GitHub Actions workflow context.

The attestation job receives only the additional `id-token: write` and `attestations: write` permissions required to request a short-lived Sigstore signing certificate and publish the attestation. These permissions are scoped to the SBOM-generation job.

These attestations establish the provenance of the SBOM documents; they do **not** attest to an Android APK, certify that the dependency inventory is complete or vulnerability-free, or replace APK signing. The submitted Myket APK is not built, signed, published, or changed by this workflow.

After a successful workflow run, an SBOM file's attestation can be checked with GitHub CLI, for example:

```bash
gh attestation verify path/to/bom.json -R sepehrirl/Phonexray
```

Verification must succeed against the expected repository identity before trusting the provenance claim.

## GitHub Actions pinning

All third-party GitHub Actions and the OSV reusable workflow referenced by the repository's workflow files are pinned to full 40-character commit SHAs. A short version comment is retained beside each reference for maintainability. The pins were resolved from the upstream repositories' Git references; where the upstream tag was annotated, its target commit was used rather than the tag-object SHA.

Pinned action releases currently include:

- `actions/checkout` v4
- `actions/setup-java` v4.9.1
- `gradle/actions/setup-gradle` v4.4.3
- `actions/upload-artifact` v4.6.2
- `actions/setup-node` v4.4.0
- `github/codeql-action` v4
- `actions/dependency-review-action` v4.7.4
- `actions/attest` v4.2.2
- `google/osv-scanner-action` v2.7.1 reusable workflow

Pinning prevents a mutable version tag from silently changing the code executed by a workflow. It does not eliminate vulnerabilities in the pinned action itself; pins must be reviewed and deliberately updated as upstream releases and security advisories evolve. Dependabot can propose updates to SHA-pinned GitHub Actions, but those changes still require review.

The Gitleaks scanner in `secret-history-scan.yml` uses the official `ghcr.io/gitleaks/gitleaks` v8.24.2 multi-platform image, pinned by its immutable OCI index digest (`sha256:b5918eb91b8d2473cec722f066abb4352e4ffdc4ec9f4283ec143aba9ec9ebc4`). This prevents the workflow from silently receiving different image contents if a version tag is ever moved. The digest must be deliberately refreshed when upgrading Gitleaks; digest pinning does not replace review of upstream security advisories.

## Artifact scope

The SBOM workflow produces dependency inventory documents, provenance attestations for those documents, and vulnerability scan results only. It does not build, sign, publish or replace the Android application. No submitted Myket APK is modified by this workflow.

## Remaining work

- [ ] Verify all workflows pass, including the OSV reusable workflow and attestation step, on GitHub Actions.
- [ ] Inspect SBOM component counts, metadata, Package URL coverage and dependency relationships in both formats.
- [ ] Repair and commit a valid npm lockfile before claiming reproducible Worker dependency resolution.
- [ ] Triage any OSV, CodeQL and Dependency Review findings.
- [x] Pin all GitHub Actions and reusable workflows to reviewed full commit SHAs.
- [x] Pin the Gitleaks container to an immutable image digest.
- [ ] Update the main compliance roadmap after this automation PR is accepted.
