# PhoneXray Engineering and UI Rules

## Project facts
- Native Android app: Kotlin + Jetpack Compose + Material 3.
- Package: com.sepehrirl.phonexray.
- Current build uses Compose BOM 2025.02.00, compileSdk/targetSdk 35, minSdk 26, JDK 17.
- Architecture is MVVM with StateFlow/Coroutines and offline-first local storage.
- Navigation currently uses androidx.navigation:navigation-compose 2.8.8 (Navigation Compose 2); do not migrate to Navigation 3 as part of ordinary UI work.
- Preserve the app's Persian-first localization, RTL behavior, English option, and system-following theme default.
- Keep the existing green/black PhoneXray brand identity unless a deliberate redesign is approved.

## UI quality bar
- Prefer native Material 3 components and coherent design tokens over one-off styling.
- Use Material 3 Expressive patterns only when supported by the project's pinned dependencies; do not upgrade Compose/Gradle/Kotlin just to use a new component.
- Design for compact phones first, then verify larger windows and font scaling.
- Support RTL and long Persian labels in every new screen.
- Provide loading, empty, unavailable, restricted, and error states where relevant.
- Maintain 48dp minimum interactive targets, meaningful accessibility semantics, and sufficient contrast.
- Animations must be purposeful, short, interruptible, and respectful of reduced-motion preferences; avoid decorative perpetual motion.
- Avoid generic dashboard grids, excessive rounded cards, unnecessary gradients, and visual clutter.
- Do not invent hardware readings or hide unavailable states behind fake values.

## Safety and compatibility
- Do not add Android permissions, network services, analytics, trackers, or third-party UI dependencies without explicit review and justification.
- Do not change application behavior while performing a visual-only redesign.
- Keep existing tests and add Compose/UI tests for behavior changed by UI work.
- Before claiming completion, run the available unit tests, lint, and release build workflows. A CI pass does not replace physical-device visual testing.
- Read relevant skills under .github/skills/ before UI changes.
