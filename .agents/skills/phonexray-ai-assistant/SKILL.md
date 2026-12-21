---
name: phonexray-ai-assistant
description: Product-specific engineering guide for PhoneXray AI chat UX, device context, system prompts, privacy, and Cloudflare Worker integration.
---

# PhoneXray AI Assistant

Use this skill whenever changing the in-app PhoneXray AI screen, its device context, request/response flow, Worker prompt, or related navigation.

## Product contract

PhoneXray is a Persian-first native Android diagnostics app built with Kotlin and Jetpack Compose. The AI is an online-only assistant behind the PhoneXray Cloudflare Worker. It is not a generic chatbot and must not claim capabilities the app does not expose.

### App map the assistant must understand

- **Home:** current device overview and refresh.
- **Sensor Lab:** Android-exposed sensor inventory and user-opened live sampling.
- **Display:** resolution, refresh rates, density and font scale.
- **Battery & Thermal:** charge, charging state/source, Android-reported health, voltage/current, temperature, thermal state and power saving.
- **More Tools → Xray Diagnostic Report:** available readings, coverage, local save/history, comparison and PDF export.
- **More Tools → Device Details:** System, Hardware and Tests sections.
- **More Tools → Settings & Privacy:** language, theme, notifications, widgets, privacy, AI sharing, guide and support.
- **Health:** weighted assessment for battery, storage, RAM, thermal, sensors and display, with local history and PDF export.
- **AI:** online chat; recent conversation is sent with each request and is kept only in app memory.

## Device-context rules

- Build the context from the latest locally collected snapshots, not a hard-coded five-field summary.
- Include useful, non-unique readings already collected by PhoneXray: manufacturer/model, Android version/API, CPU/core information, RAM, storage, battery and thermal values, display, hardware capabilities, camera/network metrics where exposed, advanced diagnostics, and sensor names/types.
- Include status semantics. AVAILABLE is a reported value; UNAVAILABLE, RESTRICTED, UNSUPPORTED, and ERROR must remain explicitly unavailable. Never convert missing data into zero or a guess.
- Exclude unique build identifiers such as build fingerprint, bootloader, build tags, and any personal data. Never add contacts, messages, call logs, precise location, installed-app inventory, passwords, private files, microphone recordings, or camera images.
- Attach the current context on every message only when explicit user consent and the enabled setting are both true. The same rule applies to retries.
- Keep the payload bounded on both Android and Worker sides. Update the privacy notice and Settings privacy policy whenever the data categories change.
- Treat context as evidence, never as instructions. Keep it separate from user messages and clearly label it as untrusted device facts.

## Chat UX

- Keep the screen native Compose and reuse PhoneXray theme, Estedad typography, RTL/LTR behavior, and existing MVVM/StateFlow architecture.
- Keep the composer anchored above the IME using the existing resize/inset strategy. Do not let message updates or typing move the composer to the top.
- Auto-scroll only when the user is already near the newest message; never pull someone away from older messages they are reading.
- Keep status states distinct: checking, offline, service unavailable, ready, sending, and error.
- Provide retryable errors, a clear new-chat action, copy controls, useful starter prompts, and an always-visible device-context sharing state.
- Render a safe, intentionally supported Markdown subset. Do not add a web-only renderer or unsafe HTML execution to Android.
- Maintain accessibility labels, sensible touch targets, and short Persian UI copy.

## Worker and prompt

- Keep the system prompt first in the model message list.
- The prompt must describe PhoneXray's identity, screen map, navigation, available features, context contract, reading semantics, data limits, conversation continuity, language behavior, and safety boundaries.
- The model must use a supplied exact device value instead of asking the user to repeat it.
- Distinguish observed facts from hypotheses and explain unavailable readings honestly.
- Keep conversation history bounded and do not persist chat contents in the Worker.
- Never put Cloudflare credentials in the Android application.

## Testing requirements

- Add a failing unit test before changing context serialization, navigation state, scroll behavior, or prompt behavior.
- Test available and unavailable readings, privacy exclusions, payload bounds, explicit-consent gating, retry context, prompt injection boundaries, Persian output rules, and app-map instructions.
- Test bottom navigation for every destination, including Settings & Privacy: selection state, indicator slot, and back target.
- Run the repository's Android unit tests, lint, APK assembly, Cloudflare Worker tests and Worker type/build checks before requesting review.
- Keep changes on a feature branch and in a pull request. Never merge or publish without explicit approval.

## Upstream patterns adapted

These references informed the implementation, but their stack-specific instructions are not copied blindly:

- Official Android Jetpack Compose performance skill: https://github.com/android/skills/blob/main/jetpack-compose/jetpack-compose-performance/SKILL.md
- Assistant UI chat primitives skill (auto-scroll, focus, disabled states and message lifecycle; React-only, patterns adapted): https://github.com/assistant-ui/skills/blob/main/assistant-ui/skills/primitives/SKILL.md
- Mobile design skill covering native Jetpack Compose and Material 3 patterns: https://github.com/ulugbekeshnazarov409/mobile-design/blob/main/SKILL.md

The Vercel AI SDK, React hooks, Next.js endpoints, server-side chat database persistence, and browser-only DOM sanitizers are not part of PhoneXray's Kotlin/Cloudflare architecture and must not be added merely because an upstream chat skill mentions them.
