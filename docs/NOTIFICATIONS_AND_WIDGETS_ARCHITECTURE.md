# PhoneXray notifications and home-screen widgets

## Approved scope

- Notifications: both an ongoing smart status card and event-based warning alerts.
- Widgets: compact, medium, and large diagnostic widgets with direct launcher pinning from Settings.
- Persian-first presentation with English strings, RTL support, and the existing green/black brand.
- No account, analytics, or additional network service is introduced by these features.

## Platform-aware behavior

### Smart status notification

The ongoing notification is a **last-known snapshot**, not a claim that the phone is being continuously monitored. It is refreshed after PhoneXray collects diagnostics while the app is active. It must include the last update time and a clear action to open PhoneXray. It must not start a foreground service merely to keep a decorative notification alive.

### Warning alerts

Alerts are evaluated from values Android actually reports. Missing, restricted, or invalid values are ignored rather than guessed. Alerts are deduplicated so repeated refreshes do not repeatedly notify for the same condition. The initial policy uses conservative thresholds: battery at or below 15%, battery temperature at or above 45°C, and Android thermal status severe or higher. These are informational prompts, not medical or hardware-safety guarantees.

Background alert monitoring is not promised in this first implementation. It would require a separately designed, user-started monitoring mode and a compliant foreground-service declaration, runtime notification permission handling, and clear battery-use disclosure.

### Home-screen widgets

- Small: compact battery and temperature glance.
- Medium: battery, temperature, RAM, storage, and last update.
- Large: full battery, temperature, memory, storage, CPU core count, and last update.
- All expose a refresh action and open the app when the main surface is tapped. Settings uses Android's supported request-pin flow; the user confirms placement in the launcher.
- The system controls widget refresh scheduling. A 30-minute platform update interval is used as a fallback; app refreshes and explicit widget refresh actions can update it sooner.
- No five-second polling, alarms, or background loops are used for widgets.

## Delivery phases

1. **Policy foundation:** deterministic alert classification with unit tests.
2. **Notification delivery:** notification channel, Android 13+ permission flow, ongoing last-known status notification, deduplicated warning alerts, and settings controls.
3. **Widget data and provider:** safe snapshot model, widget provider, explicit refresh/open actions, and bounded system-managed refresh.
4. **Layouts and localization:** branded compact/expanded notification RemoteViews, a monochrome status-bar icon, three responsive widget sizes, Persian/English resources, RTL, and unavailable states.
5. **Verification:** unit tests, Android CI/lint/build, manifest review, permission review, and manual launcher/notification shade testing on physical devices.

## Privacy and resource limits

- No device identifiers, location, account details, or AI context are included in notifications or widget snapshots.
- Only the minimum diagnostic values needed for the visible status are stored in app-private preferences for rendering.
- No continuous background polling is added.
- Android 13+ notification permission is requested in context and the app remains usable if permission is denied.
- User-facing controls must allow disabling the ongoing status and warning alerts independently.
