# PhoneXray Privacy Policy

**Last updated:** 2026-12-24  
**Applies to:** PhoneXray for Android and the optional PhoneXray AI service.

PhoneXray is a device-diagnostics application. Core diagnostics are designed to run on the device. The optional AI assistant uses an online service and is governed by the additional disclosures below.

This document describes the behavior documented in the repository at the date above. It is not a certification, legal opinion, or promise that third-party infrastructure has no independent processing. The app and service may change; this policy must be reviewed whenever their data flows change.

## 1. Information processed on your device

Depending on the feature you use, PhoneXray may read Android-provided device and system information, including:

- Device manufacturer, model, Android version, build and platform properties.
- Available processor, memory, storage, display, battery, thermal, sensor and connectivity readings.
- Diagnostic results and reports generated from those readings.
- App preferences, such as language, theme and notification settings.

Core diagnostics and report generation are designed to run locally. Report history and app preferences are stored locally by the app. The Android manifest disables Android app backup for this application. The app does not require an account to use its core diagnostics.

Some readings may be unavailable, restricted by Android, or unsupported by a device. PhoneXray should label these states rather than invent a value.

## 2. Optional AI assistant

The AI assistant requires an internet connection. When you send a message:

- The message history included in the request is sent to the PhoneXray Cloudflare Worker.
- A minimized device summary may also be sent only after the app's first-use device-context disclosure has been accepted. This sharing can be disabled in the app's privacy/settings controls.
- The Worker forwards the request to Cloudflare Workers AI to generate a response.
- The Worker source is designed not to persist conversations or log prompt contents.

Do not submit passwords, authentication codes, account credentials, private keys, or other sensitive personal information to the AI assistant.

The Worker uses the connecting IP address supplied by Cloudflare as a temporary in-memory key for request throttling. The reviewed Worker code does not write that key or conversation content to a persistent database. Cloudflare's own network, security, service and AI processing may involve metadata handling under Cloudflare's terms and privacy documentation; PhoneXray does not control those independent systems.

## 3. Reports and sharing

Diagnostic reports and report history are stored locally by the app. Creating a PDF does not, by itself, upload the report to PhoneXray. If you choose Android's share action, the selected file is handed to the app or destination you choose; that recipient's privacy practices then apply.

## 4. Notifications and permissions

PhoneXray declares internet, network-state and notification permissions in its Android manifest. Notifications are an optional app feature. Android may display a runtime notification-permission prompt on supported versions when notification functionality is enabled.

The app does not require root access for its documented core diagnostics.

## 5. Analytics, advertising and sale of data

The repository's documented product design does not describe an advertising profile or sale of personal information. This statement should not be interpreted as a guarantee about independent processing by Android, Cloudflare, the AI model service, your device manufacturer, or apps you choose when sharing a report.

## 6. Retention and deletion

Local report history and preferences remain on the device until you delete the relevant records, clear app data, or uninstall the app, subject to Android/device behavior and any copies you separately export or share.

The Worker source does not persist chat transcripts. Its in-memory rate-limit state is temporary and is not a durable conversation store. Cloudflare may independently process service metadata under its own policies.

## 7. Children's privacy

PhoneXray is a general-purpose device utility and is not designed to collect a child's identity or to require an account. Users should not submit personal or sensitive information to the optional AI assistant. Parents or guardians should supervise use where required by local law.

## 8. Security

PhoneXray uses Android's application sandbox and a server-side Worker for optional AI requests. The repository includes a security reporting process in [SECURITY.md](SECURITY.md). No software can be guaranteed completely secure; do not send secrets or highly sensitive information through the app.

## 9. Your choices

You can:
- Use core diagnostics without using the optional AI assistant.
- Decline or disable sharing of the minimized device summary.
- Choose whether to create or share a PDF report.
- Manage notification settings through the app and Android settings.
- Delete locally stored app data using Android's app controls.

## 10. Third-party services and licenses

The optional AI service is hosted on Cloudflare. Android platform components and bundled third-party libraries are subject to their own terms and licenses. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and [DEPENDENCY_LICENSE_INVENTORY.md](DEPENDENCY_LICENSE_INVENTORY.md).

## 11. Contact and policy updates

For privacy questions, contact: **sepehr2sodoury@gmail.com**.

Updates to this document will be published in the PhoneXray repository. The “Last updated” date above identifies the current published revision.
