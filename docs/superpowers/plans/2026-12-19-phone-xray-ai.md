# PhoneXray AI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add an online PhoneXray AI assistant backed by Cloudflare Workers AI, reachable from the dashboard, with explicit network/service states and privacy-preserving optional diagnostics context.

**Architecture:** Android calls a PhoneXray-owned Cloudflare Worker. The Worker validates bounded chat requests and invokes a Workers AI binding; Cloudflare credentials and model configuration remain server-side. The Android app uses its existing Compose/MVVM/StateFlow stack and does not persist cloud chat history in v1.

**Tech Stack:** Kotlin, Jetpack Compose, Coroutines, Android ConnectivityManager, Cloudflare Workers, Workers AI, Wrangler (only for this Worker project), Vitest/Workers runtime tests.

**Spec:** `docs/superpowers/specs/2026-12-19-phone-xray-ai-design.md`

## Global Constraints
- Keep the existing package, minSdk 26, compileSdk/targetSdk 35, JDK 17, Compose BOM 2025.02.00, and Navigation Compose 2.8.8.
- Preserve Persian-first copy, English option, RTL, and system-following theme.
- Never put Cloudflare credentials or account tokens in the Android APK.
- Never send hardware context unless the user explicitly enables it for that message.
- Do not transmit device identifiers, location, installed-app lists, or saved reports.
- Bound message length, history count, output tokens, network timeouts, and request size.
- Do not persist chat content in v1 or log prompt contents in the Worker.
- Do not add analytics, tracking, or unrelated dependencies.

## Review Focus
- Android reports internet available while the Worker is down: show service unavailable, not Online.
- Captive portal or restricted network: health request fails gracefully and can be retried.
- User submits empty or very long messages: reject locally and on the Worker.
- User leaves the chat during a request: cancel the client call and avoid stale UI updates.
- Diagnostic context is disabled: no hardware readings are included in the outgoing payload.

---

### Task 1: Cloudflare Worker API

**Files:**
- Create: `cloudflare/phone-xray-ai/src/index.ts`
- Create: `cloudflare/phone-xray-ai/wrangler.toml`
- Create: `cloudflare/phone-xray-ai/package.json`
- Create: `cloudflare/phone-xray-ai/tsconfig.json`
- Create: `cloudflare/phone-xray-ai/vitest.config.ts`
- Create: `cloudflare/phone-xray-ai/test/worker.test.ts`
- Create: `cloudflare/phone-xray-ai/README.md`

**Interfaces:**
- `GET /health` returns JSON with service status and a stable API version, without invoking the model.
- `POST /v1/chat` accepts `{ messages: [{ role: "user" | "assistant", content: string }], diagnosticsContext?: string }` and returns `{ reply: string, model: string }`.
- Worker environment exposes the Workers AI binding and a model identifier variable; secrets are never committed.

- [ ] Write failing tests for health response, method/path rejection, malformed/oversized requests, role validation, and inference response handling.
- [ ] Run Worker tests and confirm they fail because the Worker handler is not implemented.
- [ ] Implement bounded request parsing, safe JSON errors, Workers AI binding call, no prompt logging, and health response.
- [ ] Run Worker tests and type-check; confirm all pass.
- [ ] Document local setup and deployment without including secrets.

### Task 2: Android connectivity and API layer

**Files:**
- Create: `app/src/main/java/com/sepehrirl/phonexray/ai/PhoneXrayAiModels.kt`
- Create: `app/src/main/java/com/sepehrirl/phonexray/ai/PhoneXrayAiRepository.kt`
- Create: `app/src/main/java/com/sepehrirl/phonexray/ai/PhoneXrayAiViewModel.kt`
- Create: `app/src/test/java/com/sepehrirl/phonexray/ai/PhoneXrayAiStatusTest.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/build.gradle.kts` only if a dependency is demonstrably needed.

**Interfaces:**
- Status enum: `CHECKING`, `OFFLINE`, `SERVICE_UNAVAILABLE`, `READY`, `SENDING`, `ERROR`.
- Repository exposes `suspend fun checkStatus(): AiServiceStatus` and `suspend fun sendMessage(messages: List<AiChatMessage>, diagnosticsContext: String?): AiChatResult`.
- ViewModel exposes StateFlow for status, messages, sending state, and errors.

- [ ] Write failing unit tests for status mapping and input validation.
- [ ] Run focused tests and confirm expected failures.
- [ ] Implement Android internet/capability check and Worker health check as distinct states.
- [ ] Implement bounded HTTP calls with coroutine cancellation and explicit timeouts.
- [ ] Add INTERNET and ACCESS_NETWORK_STATE permissions only.
- [ ] Run focused and full Android unit tests.

### Task 3: Dashboard entry and chat UI

**Files:**
- Modify: `app/src/main/java/com/sepehrirl/phonexray/ui/PhoneXrayApp.kt`
- Create: `app/src/main/java/com/sepehrirl/phonexray/ui/PhoneXrayAiScreen.kt`
- Modify: `app/src/main/java/com/sepehrirl/phonexray/MainActivity.kt` only if dependency wiring requires it.

**Interfaces:**
- Dashboard receives an `onOpenAi` callback and displays the current AI service status.
- Chat screen receives the AI ViewModel and existing language/theme state.
- Quick prompts are localized and populate/send ordinary user messages; no hidden data upload.

- [ ] Add UI tests or testable composable/state coverage for offline, checking, ready, and service-unavailable presentation.
- [ ] Add a dashboard AI card with accessible click target and status label.
- [ ] Add chat screen with greeting, quick prompts, message bubbles, composer, loading, retry, and error states.
- [ ] Add an explicit per-message diagnostic-context toggle and preview of what will be shared.
- [ ] Verify Persian RTL, English LTR, compact phone layout, and font scaling.

### Task 4: Cloudflare deployment and integration

**Files:**
- Modify Worker configuration with actual non-secret deployment settings.
- Modify Android endpoint configuration with the deployed public Worker URL.

- [ ] Check the connected Cloudflare account's existing Workers and workers.dev availability before creating resources.
- [ ] Deploy the Worker with Workers AI binding and server-side model configuration.
- [ ] Apply request rate limiting and verify health endpoint.
- [ ] Set the Android base URL to the deployed Worker URL; do not add credentials to the app.
- [ ] Exercise one successful Persian prompt and failure paths against the deployed Worker.

### Task 5: Verification and delivery

- [ ] Run Worker tests and type-check.
- [ ] Run `./gradlew testDebugUnitTest lintDebug assembleDebug` through CI.
- [ ] Inspect changed files and confirm no secrets, device IDs, or prompt logging.
- [ ] Open a PR; do not merge until CI is green and the user has reviewed the feature.
- [ ] Deliver an installable signed APK only after the release workflow has produced and verified it.
