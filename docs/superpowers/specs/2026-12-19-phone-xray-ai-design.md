# PhoneXray AI Design

## Intent
Add a Persian-first online AI assistant to PhoneXray. Users open it from a prominent AI entry on the home dashboard, see whether the phone has internet and whether the PhoneXray AI service is reachable, and chat with a Cloudflare-hosted model.

## Goals
- Add an accessible AI entry point to the home dashboard.
- Distinguish device offline, backend unreachable, AI service unavailable, ready, and request-in-progress states.
- Provide a simple chat UI with Persian and English copy matching the existing app theme and RTL behavior.
- Run inference through a Cloudflare Worker using a Workers AI binding; never place Cloudflare credentials in the APK.
- Keep diagnostic context opt-in and limited to the specific values the user chooses to share.
- Bound request size, conversation history, and response length; provide clear retryable errors.

## Non-goals
- Offline inference.
- User accounts, cross-device chat sync, or cloud-stored conversation history.
- Automatic upload of diagnostic reports or device identifiers.
- Claiming the model has measured hardware facts that were not supplied by Android.

## Approaches
1. Direct Android-to-Workers-AI API: rejected because it would require shipping a Cloudflare credential or exposing account-scoped access in the APK.
2. PhoneXray-owned Cloudflare Worker proxy with Workers AI binding: selected because it keeps credentials and model selection server-side, centralizes validation/rate limiting, and gives the app one stable API.
3. Third-party AI gateway: rejected for the first version because it adds another provider and operational surface without a current requirement.

## User experience
- Home dashboard: a prominent PhoneXray AI card/icon with a concise service status.
- Opening the card runs separate checks for Android internet capability and the Worker health endpoint. Internet availability alone must not be presented as AI availability.
- Chat screen: welcome message, quick prompts (CPU, battery, temperature, report explanation), message list, input field, send/retry controls, and a visible service state.
- Hardware context is never sent automatically. A clear user-controlled option allows sharing a minimal current diagnostics summary with a question.

## Backend/API
- Cloudflare Worker endpoint: GET /health and POST /v1/chat.
- Worker uses a Workers AI binding, validates JSON, message roles and lengths, caps history and output tokens, and returns structured errors.
- Apply edge rate limiting and basic abuse controls. Do not rely on an API secret embedded in the Android APK.
- Keep the selected model configurable on the Worker; choose it after checking the current catalog and evaluating Persian quality, latency, and cost.
- Do not persist chat content in the first version. Worker logs must not include prompts or diagnostic payloads.

## Android implementation
- Kotlin + Jetpack Compose, existing MVVM/StateFlow patterns.
- Add only INTERNET and ACCESS_NETWORK_STATE permissions, required for the explicitly requested online feature and connectivity status.
- Use the existing theme, language preference, and RTL provider. No new UI dependency.
- Use coroutine-based networking off the main thread, bounded timeouts, cancellation, and user-facing error mapping.
- Keep chat history in memory for the session only in the first release.

## Privacy and safety
- Explain that messages are sent to Cloudflare for inference.
- Do not send IMEI, serial number, phone number, precise location, installed-app list, or account identifiers.
- Diagnostic context is opt-in and minimized; do not send saved PDF/history unless explicitly selected in a later feature.
- No claims that AI output is a certified diagnosis; recommendations are informational and should suggest professional service for safety-critical hardware issues.

## Acceptance criteria
- Dashboard entry is visible and usable in Persian and English.
- Connectivity UI differentiates offline from backend/AI failures.
- A successful request returns a model response through the Worker.
- Empty, oversized, malformed, timed-out, rate-limited, and server-failure cases show safe, understandable errors.
- No Cloudflare secret is present in app source, resources, or BuildConfig.
- Unit tests cover connectivity state mapping, request validation, and error mapping.
- Android CI and Worker tests/build checks pass before merge.
