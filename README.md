# PhoneXray

**Know your phone. Down to its core.**

PhoneXray is a native Android device diagnostics app built with Kotlin and Jetpack Compose. It is designed to work offline, without root access or an account.

## Project status

Early MVP foundation. The current build establishes the native app, a live device overview, source-aware diagnostic readings, and CI packaging. Hardware coverage and the remaining labs are being added incrementally.

## Principles

- Native Android; no web wrapper.
- Offline-first and local-only diagnostics.
- No root access.
- No fabricated hardware values: unsupported or restricted readings are explicitly labelled.
- Each diagnostic reading records its source, status, confidence, and capture time.
- Permissions are requested only when a future feature genuinely requires them.

## Build

Requirements: JDK 17, Android SDK 35, and Gradle 8.11.1.

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Current MVP coverage

- Device manufacturer, model, Android release, and API level
- Runtime-reported processor core count
- System memory and data-partition storage
- Battery percentage and reported battery temperature
- Sensor inventory count
- Public Android thermal status when available

## Known platform limits

Android does not expose every chipset, GPU, CPU frequency, battery-health, or thermal-zone detail through stable public APIs on every device. PhoneXray will show these as unavailable, restricted, or unsupported rather than inventing values.

## Privacy

The app does not upload diagnostic data, read private data from other apps, or require an account.
