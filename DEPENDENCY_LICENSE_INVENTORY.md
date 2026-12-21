# PhoneXray dependency license inventory

Last generated and reviewed: 2026-12-20  
Source: GitHub Actions run 50629947045, commit `29050fcfdef8e4e1ebd925f5924264c7eb8eb55a`.

This is a resolved dependency metadata inventory for the audited Android release runtime graph and the Cloudflare Worker npm toolchain graph. It is not a legal opinion. License metadata must still be checked against upstream license texts before distributing any dependency or build artifact.

## Android release runtime graph

- **117 resolved artifacts** in `releaseRuntimeClasspath`.
- **116 artifacts** report Apache-2.0 metadata (two equivalent upstream labels: “The Apache Software License, Version 2.0” and “The Apache License, Version 2.0”).
- **1 artifact** reports BSD-3-Clause.
- All 144 entries include both a license name and license URL.
- Haze 1.5.4 and its Android/materials artifacts are included and report Apache-2.0.
- The report's `importedModules` list is empty; this report does not prove that every Gradle build plugin or plugin transitive is covered.

The machine-readable Android report and HTML inventory were uploaded in the CI artifact `PhoneXray-dependency-license-audit`.

## Cloudflare Worker npm graph

The resolved npm report contains **147 records**, including the private root project record. The root project is `UNLICENSED` because it is private and is not a third-party package. The other 146 toolchain packages have license metadata:

| Reported license | Package records |
|---|---:|
| MIT | 120 |
| Apache-2.0 | 9 |
| MIT OR Apache-2.0 | 5 |
| ISC | 3 |
| LGPL-3.0-or-later | 2 |
| BSD-3-Clause | 2 |
| BSD-2-Clause | 2 |
| Apache-2.0 AND LGPL-3.0-or-later AND MIT | 1 |
| CC0-1.0 | 1 |
| 0BSD | 1 |

The two LGPL-3.0-or-later records are `@img/sharp-libvips-linux-x64@1.3.4` and `@img/sharp-libvips-linuxmusl-x64@1.3.4`. The dual/triple-licensed `@img/sharp-wasm32@0.35.5` also includes LGPL-3.0-or-later. These appear in the Wrangler development/tooling dependency graph; the Worker package declares no production dependencies, and the production-only report contains only the private root project. Confirm that none of these toolchain artifacts are redistributed as part of the Android app or deployed Worker before making any distribution claim.

Other non-MIT metadata in the toolchain graph includes CC0-1.0, BSD-2-Clause, BSD-3-Clause and 0BSD packages. Retain the relevant notices if any of these packages are redistributed.

## Existing bundled assets and notices

- Estedad variable font: SIL Open Font License 1.1; full notice at `app/src/main/assets/fonts/OFL-Estedad.txt`.
- Haze 1.5.4: Apache License 2.0; source and license at https://github.com/chrisbanes/haze/tree/1.5.4 and notice in `THIRD_PARTY_NOTICES.md`.
- Android UI engineering skill materials: MIT; upstream notice retained in `.github/skills/android-ui-engineering/LICENSE`.
- Modern Jetpack Compose skill materials: MIT; upstream notice retained in `.github/skills/modern-jetpack-compose/LICENSE`.
- PhoneXray name, logo, and original screenshots are project branding/assets and are not granted under the source-code MIT license; see `THIRD_PARTY_NOTICES.md`.

## Remaining verification

- [ ] Resolve and separately audit Gradle build plugins and their transitive dependencies; the current Android report has no imported modules.
- [ ] Inspect upstream license texts for all dual/multi-licensed packages and decide whether any are redistributed.
- [ ] Confirm the Worker deployment bundle does not include development-only Wrangler dependencies.
- [ ] Regenerate and commit a reviewed npm lockfile, then prove `npm ci` succeeds. The attempted CI `npm ci` failed because the generated lockfile did not satisfy the resolved `@types/node` and `undici-types` requirements; CI was reverted to `npm install` until the lockfile is repaired.
- [ ] Re-run the report after dependency or plugin upgrades.
- [ ] Keep all required NOTICE/copyright texts with redistributed source or binary artifacts.

Do not describe this file as a complete SBOM or a complete legal clearance. The counts above describe the exact CI-resolved graph from the cited run.
