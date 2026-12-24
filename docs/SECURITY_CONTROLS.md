# PhoneXray Security Controls

**Review date:** 2026-12-24  
**Scope:** Android application, source repository, CI and optional Cloudflare AI Worker.

This document records controls visible in the repository. It is not a penetration-test report, independent audit, certification, or guarantee of security.

## Controls observed in the repository

### Android application

- Core diagnostics are designed to run locally without root access or an account.
- The manifest sets `android:allowBackup="false"`.
- The manifest declares only internet, network-state and notification permissions in the reviewed baseline.
- The FileProvider is non-exported and grants URI permissions for explicit file sharing.
- Device readings are intended to be source-aware; unsupported or restricted values should not be fabricated.
- AI context sharing is described as optional and subject to an in-app first-use disclosure.

### Cloudflare Worker

- Request bodies are bounded to 65,536 bytes.
- The Worker validates message count, role, content length and optional diagnostic-context length.
- The Worker has an in-memory per-IP request throttle.
- Responses include `cache-control: no-store` and `x-content-type-options: nosniff`.
- Prompt contents and chat transcripts are not written to a persistent database by the reviewed Worker source.
- Model credentials and Cloudflare account credentials are intended to remain server-side, not in the Android application.

### Repository and CI

- The repository contains a private vulnerability reporting process in [SECURITY.md](../SECURITY.md).
- CI includes Android build/test and dependency-license / secret-scan checks.
- CodeQL analysis is configured for Java/Kotlin and JavaScript/TypeScript.
- Dependency Review checks dependency changes in pull requests.
- Dependabot checks Gradle, npm and GitHub Actions dependencies on a weekly schedule.
- CycloneDX SBOMs are generated for the Android Gradle build and the resolved Worker npm dependency tree.
- Dependency license metadata is tracked in [DEPENDENCY_LICENSE_INVENTORY.md](../DEPENDENCY_LICENSE_INVENTORY.md).

## Known limitations and work still required

- Automated scanners identify known patterns and advisories; they do not prove that the application is secure.
- The Worker throttle is best-effort process memory, not a globally consistent abuse-control system. Configure and verify Cloudflare edge-level rate limiting before broad public exposure.
- Review Cloudflare account logging, retention, AI terms, subprocessors and regional processing separately; repository source cannot prove those account-level settings.
- This review does not establish app-level encryption for Room or DataStore. Do not claim that locally stored records are end-to-end encrypted.
- No independent penetration test, SOC 2 report, ISO 27001 certificate, or government security certification is asserted by this repository.
- Review all exported Android components, deep links, network security configuration and file-sharing paths before each major release.
- Verify release signing, key custody, artifact provenance and reproducible-build posture separately.
- SBOMs describe resolved dependencies at build time; they are not a guarantee that every external runtime service or account-level component is represented.

## Vulnerability reporting

Follow [SECURITY.md](../SECURITY.md). Do not publish exploit details or include real personal data, credentials, signing keys or private diagnostic reports in public issues.

## Release security checklist

- [ ] Android unit tests, lint, manifest checks and release build pass.
- [ ] Secret scan passes for the complete Git history and current tree.
- [ ] Dependency vulnerability findings reviewed; accepted exceptions documented with owner and expiry.
- [ ] Dependency license inventory regenerated and reviewed.
- [ ] CycloneDX Android and Worker SBOM artifacts generated and validated.
- [ ] CodeQL findings triaged and resolved or documented.
- [ ] Worker tests and typecheck pass.
- [ ] Cloudflare edge rate limiting and account controls verified.
- [ ] Release signing secrets remain outside the repository and APK.
- [ ] Privacy policy and data-flow map match the exact release commit.
- [ ] Exported components and permissions reviewed from the merged release manifest.
- [ ] Release artifact hash and source commit recorded.
