# Contributing to PhoneXray

Thanks for your interest in improving PhoneXray!

## Before opening an issue

- Search existing issues and pull requests.
- Include the app version, Android version, device model, expected behavior, and actual behavior.
- Remove personal information from screenshots and logs.
- Never attach passwords, signing keys, API tokens, or private diagnostic reports.

## Development setup

- JDK 17
- Android SDK 35
- Gradle 8.11.1
- Node.js 22 for the optional Cloudflare Worker tests

Build and test the Android app:

```bash
gradle testDebugUnitTest --no-daemon
gradle lintDebug --no-daemon
gradle assembleDebug --no-daemon
```

Test the Worker:

```bash
cd cloudflare/phone-xray-ai
npm install
npm test
npm run typecheck
```

## Pull request expectations

- Keep changes focused and explain the user-visible impact.
- Add or update tests for behavior changes.
- Preserve Persian RTL and English LTR support.
- Do not add Android permissions, trackers, analytics, external services, or dependencies without explaining why they are necessary.
- Do not fabricate device readings. Unsupported or restricted values must remain clearly identified.
- Never include secrets, signing material, private user data, or production credentials.
- Do not make pull-request checks call the live AI endpoint or consume production service quota.
- Keep privacy disclosures synchronized with actual data flows.

By submitting a contribution, you agree that your contribution may be distributed under the project's MIT License, subject to any separately licensed third-party files you modify or add.
