# PhoneXray Data Flow Map

**Review date:** 2026-12-24  
**Baseline:** repository `main` at the time of review. Re-check against the exact release commit before each store submission.

This is an engineering data-flow record, not a legal determination or a complete third-party infrastructure map.

## Local-only paths

| Feature | Data | Destination |
|---|---|---|
| Device diagnostics | Android-exposed device, hardware, battery, display, sensor and system readings | App process |
| Xray reports | Selected diagnostic readings and assessment metadata | App process; local PDF when exported |
| Report history | Saved reports | Local Room database |
| Preferences | Language, theme and app settings | Local DataStore |
| Widgets | Last locally collected snapshot needed for widget display | Android app/widget storage |

Core diagnostics are designed to work offline. The Android manifest sets `allowBackup="false"`.

## Optional online AI path

```text
User composes a message
        |
        v
PhoneXray Android app
  - recent conversation messages
  - optional minimized device summary after first-use disclosure
        |
        | HTTPS request
        v
PhoneXray Cloudflare Worker
  - validates payload size and message shape
  - applies in-memory per-IP throttling
  - constructs system + user message payload
        |
        v
Cloudflare Workers AI
        |
        v
Worker response
        |
        v
PhoneXray Android app
```

### Data elements

- Chat content: recent messages included by the Android client.
- Device context: minimized diagnostic summary only when the documented first-use disclosure has been accepted and sharing remains enabled.
- Network metadata: the Worker reads `cf-connecting-ip` for an in-memory throttle key.
- Model processing: the Worker sends the assembled prompt to the configured Cloudflare Workers AI binding.

### Persistence boundaries

- The Worker source contains no database binding and does not write chat transcripts to durable storage.
- The rate-limit map is process memory, not a durable database. It is not a promise that Cloudflare's wider infrastructure has no metadata logs or retention.
- The app's local report history and preferences remain on the device until cleared by the user or Android app-data lifecycle.
- User-exported PDFs and content shared to other apps leave PhoneXray's control.

## Permissions observed in AndroidManifest.xml

- `INTERNET`: online AI/service connectivity.
- `ACCESS_NETWORK_STATE`: network availability checks.
- `POST_NOTIFICATIONS`: Android notifications on supported versions.

The manifest and runtime permission behavior must be rechecked whenever permissions or notification onboarding change.

## Release review checklist

- [ ] Compare this map with the exact release commit, not a feature branch.
- [ ] Inspect every network client, URL, SDK, analytics/ads dependency and background worker.
- [ ] Confirm AI consent text matches actual request construction and defaults.
- [ ] Confirm report export/share behavior and local deletion controls.
- [ ] Re-check Android manifest permissions and exported components.
- [ ] Review Cloudflare account-level logging, retention, AI terms and subprocessors separately.
- [ ] Update `PRIVACY_POLICY.md`, store privacy answers and this map together.
