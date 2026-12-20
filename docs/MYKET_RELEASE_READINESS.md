# Myket Release Readiness — PhoneXray

Last reviewed: 2026-12-19  
Official source index: https://myket.ir/kb/

This checklist is based on Myket's official developer knowledge base. It is a pre-submission engineering checklist, not a guarantee of acceptance; Myket makes the final review decision.

## 1. Official requirements reviewed

- [x] Content policy: https://myket.ir/kb/pages/content-fa/
- [x] App quality: https://myket.ir/kb/pages/app-quality-fa/
- [x] App performance: https://myket.ir/kb/pages/app-performance-fa/
- [x] Privacy, security, and access: https://myket.ir/kb/pages/privacy-security-access-info-fa/
- [x] Copyright and intellectual property: https://myket.ir/kb/pages/content-copyright-fa/
- [x] App permissions: https://myket.ir/kb/pages/app-authorizations/
- [x] App listing details: https://myket.ir/kb/pages/app-page-details-fa/
- [x] Deceptive behavior and inconsistent information: https://myket.ir/kb/pages/deceptive-behavior-and-inconsistent-info-fa/
- [x] Package/application ID: https://myket.ir/kb/pages/select-package-name/
- [x] Title: https://myket.ir/kb/pages/choose-app-title-fa/
- [x] Description: https://myket.ir/kb/pages/choose-descriptions-for-your-app-fa/
- [x] Tagline: https://myket.ir/kb/pages/choose-tagline-for-your-app/
- [x] Screenshots: https://myket.ir/kb/pages/choose-screenshots-for-your-app/
- [x] Step-by-step publishing: https://myket.ir/kb/pages/app-release/
- [x] Supporting documents: https://myket.ir/kb/pages/submit-documents/
- [x] Permissions guide: https://myket.ir/kb/pages/permissions/
- [x] Target SDK notice: https://myket.ir/kb/pages/target-sdk-34/

## 2. Current repository audit

### Verified from source

- [x] Native Android application (Kotlin + Jetpack Compose), not a WebView wrapper.
- [x] Application ID is currently `com.sepehrirl.phonexray`.
- [x] `targetSdk = 35`; this is above Myket's published minimum API 34 requirement.
- [x] `minSdk = 26`.
- [x] The app manifest declares INTERNET and ACCESS_NETWORK_STATE for connectivity checks and the online AI assistant; no broad sensitive permissions are present in the source manifest.
- [x] FileProvider is non-exported and grants URI access only for explicit PDF sharing.
- [x] No account or login flow in the current MVP.
- [x] Core diagnostics, preferences and report history are stored locally. The optional AI assistant uses a Cloudflare Worker online; submitted chat messages are sent for inference, and a minimized device summary is sent only after explicit opt-in.
- [x] PDF export is user-initiated through Android's share sheet.
- [x] Readings that Android does not expose are marked unavailable/restricted/unsupported rather than fabricated.
- [x] Hardware and battery UI contains caveats to avoid claiming access to data Android does not expose.
- [x] An in-app bilingual privacy policy is available from Settings; the AI screen also presents a persistent notice that chat messages go to the Cloudflare Worker and that request IP metadata is used transiently for rate limiting.
- [x] Device-summary sharing is clearly labelled, optional, and off by default; normal chat does not require enabling it.
- [x] Launcher app name is localized: PhoneXray (English) / فون‌اکس‌ری (Persian).

### Must be completed before submission

- [ ] Reserve `com.sepehrirl.phonexray` in the Myket developer panel and verify it is available. Do not change the Application ID after first publication.
- [ ] Confirm the public app title in Persian and English and keep it consistent with the installed app label.
- [x] Complete a source-level audit of Persian/English navigation, diagnostic labels, sensor names, status values, AI states, and known error messages. Remaining release gate: verify every screen, dialog, empty state, PDF and TalkBack reading order on physical devices; this source audit does not replace runtime accessibility testing.
- [ ] Produce at least 3 genuine screenshots captured from the final running app. Myket requires at least 3 in-app screenshots.
- [ ] Prepare a square high-resolution store icon and verify it matches the icon embedded in the APK.
- [ ] Add the final developer support email to the Myket listing. Myket's publishing guide marks the email contact as required.
- [ ] Complete the final Persian description, English description, version notes, category, and tagline in the developer panel.
- [ ] Verify the final package installs, launches, and works on several Android versions and screen sizes. Myket tests on one or more Android devices and expects no crash, freeze, stuck loading, or non-functional controls.
- [x] Source-level typography pass raises explicit small text styles on the main screen and AI screen, improves shared diagnostic headers, and standardizes minimum icon-button targets at 48dp in the AI toolbar.
- [ ] Measure rendered text against Myket's 11pt requirement and verify clipping, line wrapping, touch spacing, and font scaling on physical devices; source changes alone do not prove physical-size compliance.
- [ ] Ensure the submitted app is the complete final product, not a demo or trial build. Myket's content-quality rules say demo/trial versions are not accepted.
- [ ] Run a clean release build and inspect the APK manifest, package ID, version code/name, min/target SDK, icon, and signing certificate.
- [x] GitHub signed-release workflow and repository signing secrets are configured; before submission, verify the exact APK artifact and signature. Never commit the keystore or passwords to Git.
- [ ] Upload the signed release APK to Myket, complete the listing, and submit for review.
- [ ] Review any additional documents or approvals Myket requests in the developer panel.

## 3. Technical release gates

| Check | Current state | Release condition |
|---|---|---|
| Target SDK | 35 | Keep at least 34; re-check Myket notice before each release |
| Package ID | `com.sepehrirl.phonexray` | Reserve and freeze before publication |
| Version | 1 / 0.1.0 | Increase versionCode for every update |
| Debug APK | CI artifact only | Never submit debug build as production |
| Release signing | GitHub signed-release workflow configured | Verify exact release APK signature and metadata before upload |
| Permissions | INTERNET and ACCESS_NETWORK_STATE in source manifest | Re-audit merged release manifest after every dependency change |
| Network access | Required for optional Cloudflare AI and connectivity checks | Keep listing and privacy policy explicit that AI is online; audit network behavior |
| Privacy policy | In-app EN/FA | Keep it synchronized with actual behavior |
| Screenshots | Not prepared | Minimum 3 authentic screenshots |
| Localization | Source-level audit completed | Verify Persian/English screens, dialogs, errors and generated PDF on physical devices |
| Device testing | Not verified on physical device in CI | Manual test on real devices required |

## 4. PhoneXray-specific risk review

- Do not market the app as a hardware repair, malware scanner, security certification, or definitive device-health test.
- Do not claim exact GPU/SoC, battery lifespan, CPU frequency, or thermal-zone values unless the platform actually exposes them.
- Make it clear that the report's coverage percentage measures API data availability, not device quality.
- Make PDF sharing explicit and user-controlled; the PDF may contain device-specific technical information.
- Keep the live sensor sampler opt-in and stop sampling when its screen closes.
- Do not add broad package visibility, storage, location, phone, SMS, contacts, camera, microphone, or accessibility permissions unless a documented feature truly needs them.
- Audit transitive dependencies and the merged release manifest for unexpected permissions, receivers, services, trackers, and network behavior.
- Keep all icons, screenshots, fonts, and other assets original or properly licensed.

## 5. Listing draft

See [MYKET_STORE_LISTING_FA.md](MYKET_STORE_LISTING_FA.md) for a factual Persian description draft and proposed store metadata.

## 6. Important review notes

- Myket's official guide says every app is reviewed and may be rejected for install/runtime errors.
- The official listing-details guide requires at least three screenshots taken directly from the app.
- The official privacy/security guide requires transparent disclosure of data use and easily accessible privacy information when users can use the app without registration.
- The official target SDK notice states that from 1 Aban 1405, new apps and updates targeting below API 34 are not accepted. PhoneXray currently targets API 35.
- Myket's listing workflow requires version-change notes. For a first release, use a factual note such as «نسخه اولیه».
- Myket's guide states the support email is required in the listing.
- Myket's publishing guide warns that an app published as free cannot later be changed to paid. Confirm the pricing choice in the panel before submission.

## 7. Submission decision

**Not ready to submit yet.** The signed-release pipeline is configured, but a signed APK built from this PR head still needs to be generated and verified. Complete Persian UI, store assets, listing email, package reservation, dependency-license inventory, and multi-device runtime verification remain open.


## 8. Online AI and privacy disclosure (reviewed 2026-12-19)

PhoneXray is not an entirely offline app. Core diagnostics and report history are local. The AI screen discloses that user-submitted messages are sent to the PhoneXray Cloudflare Worker. The Worker temporarily uses request IP metadata as an in-memory rate-limit key; the app database does not store that key. Device context is optional, off by default, and sent only after an explicit user choice. The Worker does not store conversations in the app database or log prompt contents in application logs; do not extend that claim to Cloudflare's separate service-level processing or retention policies. The store listing, README, AI screen, and privacy policy must remain aligned.

## Additional compliance work completed on 2026-12-20

- Added an explicit Xray clarification on the dashboard and report screen: the app does not perform X-ray imaging; Xray is the name of its device diagnostics report.
- Added a Settings control for optional device-summary sharing with a Cloudflare consent explanation.
- Added a ViewModel-side consent gate so a saved enabled flag cannot attach device context unless explicit consent is present.
- Added unit tests for the consent gate.
- Added the Persian contract-obligations checklist at [MYKET_CONTRACT_COMPLIANCE_FA.md](MYKET_CONTRACT_COMPLIANCE_FA.md).
- Updated the resolved dependency-license inventory with the latest Android and Worker audit counts; Gradle plugin transitives, dual/multi-license review and a committed Worker lockfile remain open items.

The above are source/documentation changes only. They do not replace physical-device testing, final signed Release verification, store-panel completion or Myket review.
