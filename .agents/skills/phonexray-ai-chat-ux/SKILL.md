---
name: phonexray-ai-chat-ux
description: Compose-specific UX rules for PhoneXray AI conversations, message rendering, keyboard behavior, accessibility and navigation.
---

# PhoneXray AI Chat UX

Use for changes to PhoneXrayAiScreen, AI message bubbles, composer, suggestion prompts, and chat-specific navigation.

## Layout and interaction

- Use Jetpack Compose and Material 3 only; follow existing PhoneXrayTheme, Estedad font, dynamic colors and RTL/LTR setup.
- Keep the top status/header compact. The conversation owns the flexible height; the composer stays at the bottom and above the IME.
- Preserve the existing adjustResize + imePadding approach. Avoid nested imePadding or hard-coded keyboard heights.
- The composer must not be moved by message-list recomposition. Keep draft state saveable and message state in the ViewModel.
- Show a clear distinction between network offline, backend unavailable, ready, sending, and request error.
- Keep device-context sharing status visible even after the one-time privacy notice is dismissed.
- Disable send only for blank input or an active request. Preserve retry for retryable failures.
- New chat clears only the in-memory current conversation; do not imply cloud history or account sync exists.

## Conversation list

- Use stable message IDs as LazyColumn keys.
- Render user and assistant messages with clear visual distinction and accessible copy controls.
- Render the supported Markdown subset safely with AnnotatedString. Never execute HTML or treat model output as trusted code.
- Auto-scroll to the latest message only if the user is already near the bottom. If they have scrolled up to read older content, leave their position alone.
- Keep suggested prompts useful and relevant to device diagnostics. Tapping one fills the composer; it must not send without the user's action.
- Keep loading and error states outside the message text so they do not corrupt copied content.

## Accessibility and localization

- Every icon-only action needs a Persian and English content description.
- Use touch targets around 48 dp, visible focus/pressed states, and semantics for interactive navigation items.
- Test Persian RTL and English LTR. Do not hard-code left/right assumptions for alignment or menu placement.
- Keep Persian labels natural and concise; do not transliterate Persian text.

## Verification

- Add unit tests for scroll heuristics, Markdown formatting, error mapping and navigation behavior.
- Verify the composer with the software keyboard open, including multiline input and IME Send.
- Verify that scrolling older messages does not jump to the bottom when a response arrives.
- Run Android unit tests, lint and debug APK assembly. Physical-device checks remain required for keyboard/inset behavior.

## Upstream patterns adapted

- Assistant UI primitives skill for chat lifecycle, focus and auto-scroll patterns (React-only; principles adapted, runtime not imported): https://github.com/assistant-ui/skills/blob/main/assistant-ui/skills/primitives/SKILL.md
- Official Jetpack Compose performance skill: https://github.com/android/skills/blob/main/jetpack-compose/jetpack-compose-performance/SKILL.md
- Native mobile UI design skill with Jetpack Compose and Material 3 guidance: https://github.com/ulugbekeshnazarov409/mobile-design/blob/main/SKILL.md

This skill adapts platform-neutral interaction patterns. React/Vercel hooks, DOM sanitizers, browser-specific APIs and server-side conversation persistence do not belong in this native Kotlin app.
