---
name: compose-motion
description: Jetpack Compose animation guidance for PhoneXray navigation, transitions, selection indicators, and accessible motion.
---

# Compose Motion

Project-local implementation guide based on the upstream [athevon/genjutsu compose-motion skill](https://github.com/athevon/genjutsu/tree/main/skills/_jutsu/compose-motion).

## Use for
- Navigation selection and moving indicators.
- Screen transitions with AnimatedContent.
- Coordinated color, scale, and position animations.
- Avoiding redundant motion when the selected destination does not change.

## Preferred APIs
- `animateColorAsState`, `animateFloatAsState`, and `animateDpAsState` for single properties.
- `spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)` for calm navigation movement.
- `AnimatedContent` for state-driven page replacement.
- `Animatable` only when interruption, gesture velocity, or imperative sequencing is required.

## PhoneXray rules
- Keep the selected destination as the single source of truth.
- A click on the already-active destination must not restart animations.
- Nested diagnostics destinations (5, 6, 7, 9) keep the Tools item selected.
- Use one shared animated indicator; do not animate six unrelated selection backgrounds.
- Respect RTL layout direction and reduced-motion preferences.
- Prefer graphics transforms for icon scale; avoid per-frame layout-size changes.
- Keep screen-level transitions outside scrolling list items.

## Verification
- Unit-test destination-to-item mapping.
- Run the repository's Gradle unit tests, Android lint, and debug assembly.
- Verify on a real device for frame pacing, RTL, and accessibility.
