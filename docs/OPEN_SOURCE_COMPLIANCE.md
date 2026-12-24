# Open-source and Third-party License Compliance

**Review date:** 2026-12-24

## Project license boundary

- PhoneXray-owned source code is offered under the MIT License in the root `LICENSE` file.
- The MIT grant does not automatically cover the PhoneXray name, logo, original screenshots, or separately licensed third-party material.
- Each third-party component remains under its own license and notice requirements.
- Contributions are handled under the policy described in `CONTRIBUTING.md`; contributors should only submit material they have the right to contribute.

## Existing inventory evidence

See [DEPENDENCY_LICENSE_INVENTORY.md](../DEPENDENCY_LICENSE_INVENTORY.md) for the recorded CI inventory:

- Android release runtime graph: 117 resolved artifacts in the cited audit.
- Cloudflare Worker npm toolchain report: 147 records, including the private root project record.
- The report is explicitly preliminary and does not establish a complete SBOM or legal clearance.

Known bundled materials and notices are listed in [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md). The Estedad font is distributed under SIL Open Font License 1.1 and its full license text is bundled with the font.

## Required release process

1. Generate a fresh dependency report from the exact release commit and all shipped variants.
2. Include Gradle plugins, plugin transitives, Android runtime transitives, Worker production dependencies, build tooling, bundled fonts, icons, images and copied documentation.
3. For each artifact, record package name, exact version, source URL, license identifier, license text/notice location, and whether it is shipped in source, APK/AAB, or deployed service.
4. Resolve missing, custom, dual, multi, source-available, copyleft and unknown license metadata manually against the upstream license text.
5. Keep required copyright and NOTICE files with the relevant redistributed artifacts.
6. Confirm the Worker deployment bundle does not accidentally include development-only dependencies.
7. Regenerate this inventory after dependency upgrades and attach the generated report to the release review.
8. Do not label the project “OSI certified”, “fully cleared”, or “completely compliant” solely because an automated scanner passes.

## License decision rules

- Do not change a dependency's license or assume a permissive license based only on a package registry label.
- For dual/multi-licensed packages, record the available alternatives and the license actually relied upon.
- For LGPL/GPL/AGPL or other reciprocal licenses, review the exact distribution and linking model before redistribution.
- Do not remove upstream copyright notices.
- Do not add a license badge that implies a third-party certification.
- If the provenance or license of an asset cannot be established, replace it with an asset whose provenance and license are documented, or obtain written permission.

## Branding

The source-code MIT license does not grant rights to reuse PhoneXray's project branding. The name, logo and original screenshots are reserved project assets as described in `THIRD_PARTY_NOTICES.md`. This statement is a project notice, not a claim that a trademark registration has been granted.
