# PhoneXray

**Know your phone. Down to its core.**

PhoneXray is a native Android device diagnostics app built with Kotlin and Jetpack Compose. Its core diagnostics are designed to work offline, without root access or an account. The optional AI assistant requires an internet connection.

## Project status

Active MVP development. The app currently includes a native device overview, a searchable sensor inventory with opt-in live sampling, display diagnostics, battery and thermal diagnostics, a unified Xray report with local PDF sharing, System Intelligence for Android build and platform properties, Hardware Explorer for SoC and board identifiers plus Android-declared hardware capabilities, a persistent settings screen, language and layout-direction preferences, selectable theme mode, opt-in smart status and device-alert notifications, compact, medium, and large home-screen widgets with one-tap pinning from Settings, privacy controls, source-aware readings, and CI packaging. Room-backed local report history, PDF export, settings, and device diagnostics are implemented. Persian and English coverage is implemented across the primary screens; final physical-device localization, accessibility, and store validation remain in progress. The signed release pipeline is configured. The AI device-summary sharing control is available in Settings and is protected by explicit consent.

## Principles

- Native Android; no web wrapper.
- Core diagnostics, reports, and saved history are processed locally and can be used offline.
- The optional AI assistant is online and sends submitted chat messages to the PhoneXray Cloudflare Worker.
- No root access.
- No fabricated hardware values: unsupported or restricted readings are explicitly labelled.
- Each diagnostic reading records its source, status, confidence, and capture time.
- The Android notification permission is requested only when the user enables notifications in Settings; declining it does not block diagnostics.

## License and contributions

PhoneXray-owned source code is licensed under the MIT License; third-party assets and materials remain subject to their own licenses. See [LICENSE](LICENSE), [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), and the [open-source compliance process](docs/OPEN_SOURCE_COMPLIANCE.md). Contributions are welcome; please read [CONTRIBUTING.md](CONTRIBUTING.md). Security issues should be reported privately using [SECURITY.md](SECURITY.md).

## Privacy and security

- [PhoneXray Privacy Policy](PRIVACY_POLICY.md)
- [Data-flow map](docs/DATA_FLOW.md)
- [Security controls and limitations](docs/SECURITY_CONTROLS.md)
- [Legal and compliance readiness roadmap](docs/LEGAL_COMPLIANCE_ROADMAP.md)

These documents describe the repository's current documented behavior; they are not third-party certifications or legal advice. Review them against the exact release commit before each store submission.

## Online AI service

The core diagnostics, reports, and saved history work locally. The optional AI assistant requires an internet connection and sends the recent messages in the current conversation (up to 12) to the PhoneXray Cloudflare Worker for each reply. The current conversation exists only in app memory; it is not saved as chat history and is cleared when you start a new chat or the app process ends. A minimized device summary is sent by default only after the user approves the first-use disclosure; users can turn it off at any time in Settings or on the AI screen. The Worker does not persist conversations or log prompt contents. The preferred model is DeepSeek V4.1 Flash 1214; if the account cannot use it, the Worker falls back to GLM-4.7 Flash. The preferred model may require paid Cloudflare AI access. The service endpoint is public and subject to availability, usage limits, and Cloudflare's service terms. Do not send passwords, account credentials, or other sensitive information to the assistant.

## Build

Requirements: JDK 17, Android SDK 35, and Gradle 8.11.1.

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. CI uploads it as the `PhoneXray-debug-apk` artifact.

The debug APK is for testing only; a separately signed release build is required before store submission.

## Current MVP coverage

- Device manufacturer, model, Android release, and API level
- Runtime-reported processor core count
- System memory and data-partition storage
- Battery percentage and reported battery temperature
- Sensor inventory with name, vendor, type, range, resolution, reporting mode, and wake-up metadata
- Opt-in live sensor sampling that stops when its detail view closes
- Display resolution, current and supported refresh rates, pixel density, density scale, and font scale
- Battery status, Android-reported health state, charging source, voltage, temperature, current, and charge counter when exposed
- Unified report with per-reading value, status, source, confidence, capture timestamp, and API-availability coverage
- Local PDF export and Android share sheet; report data is not automatically uploaded
- Hardware Explorer: SoC model when exposed (Android 12+), board/hardware/device/product identifiers, supported ABIs, app process bitness, reported OpenGL ES version, and normalized Android system-feature inventory
- System build information: device codename, product, hardware, bootloader string, build fingerprint, build type/tags, security patch, kernel version, supported ABIs, process bitness, and uptime
- Public Android thermal status and power-save mode when available
- Persistent app preferences using DataStore: English/Persian selection, RTL layout direction, and dark/light/system Material theme mode (custom diagnostic panels retain the dark brand palette)
- Opt-in smart status and warning notifications; status shows the last snapshot collected while the app is active, and alerts are evaluated during app refreshes rather than through continuous background monitoring
- Compact, medium, and large Android home-screen widgets with manual refresh, launcher pinning from Settings, and OS-managed periodic refresh; the local widget snapshot is updated only when meaningful readings change
- Settings screen and navigation shell support Persian labels; deeper diagnostic copy remains English in this MVP
- Room-backed local report history with save, browse, delete, and compare-two-reports workflows
- Settings screen with local privacy information, notification controls, temporary PDF-cache cleanup, and app version

## Known platform limits

Android does not expose every chipset, GPU, CPU frequency, battery-health, or thermal-zone detail through stable public APIs on every device. PhoneXray will show these as unavailable, restricted, or unsupported rather than inventing values.

## Privacy and support

Core diagnostics and saved reports are processed and stored locally. A minimal widget snapshot and notification preferences are also stored in app-private storage on this device. The smart status notification and widgets show the latest snapshot collected while the app is active; widgets support manual refresh and Android-managed periodic updates. PhoneXray does not run continuous background polling for these features. Device alerts are evaluated when diagnostics refresh in the app. The optional online AI assistant sends the messages you submit to the PhoneXray Cloudflare Worker for inference. A short hardware summary is enabled by default after the first-use approval prompt; users can disable it in Settings or the AI screen. PhoneXray does not require an account and does not include ads or advertising-ID tracking.

The app uses Android internet and network-state permissions. Android's notification permission is requested only when you turn on notifications in Settings. It does not request contacts, SMS, call logs, location, camera, or microphone access.

For the full data-handling explanation, read the [Privacy Policy](PRIVACY_POLICY.md) and [Data Flow Map](docs/DATA_FLOW.md).

## Developer support

- Phone: 09932883293
- Email: sepehr2sodoury@gmail.com
