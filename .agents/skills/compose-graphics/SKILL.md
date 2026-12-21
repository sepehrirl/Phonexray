---
name: compose-graphics
description: Jetpack Compose graphics guidance for PhoneXray frosted-glass surfaces, blur, shadows, borders, and shader effects.
---

# Compose Graphics

Project-local implementation guide based on the upstream [athevon/genjutsu compose-graphics skill](https://github.com/athevon/genjutsu/tree/main/skills/_jutsu/compose-graphics).

## Use for
- Frosted-glass surfaces and backdrop blur.
- Rounded clipping, translucent tints, subtle rims, and elevation.
- GraphicsLayer effects and Android-version fallbacks.

## API selection
- For PhoneXray's current Compose 1.7 baseline, use the Apache-2.0 Haze 1.5.4 library (`haze` + `haze-materials`) for source-backed backdrop blur.
- Mark page content with `Modifier.hazeSource(state)` and render the foreground pill with `Modifier.hazeEffect(state, HazeMaterials.ultraThin(...))`.
- Do not use `Modifier.blur` as a substitute: it blurs the composable's own content, not the content behind it.
- Use `graphicsLayer { renderEffect = ... }` for effects on the layer's own rendered content.
- Do not adopt Compose `Modifier.backdropBlur` unless the project intentionally upgrades to a Compose/AGP/compileSdk combination that supports its newer alpha API.

## PhoneXray rules
- The navigation surface itself is the only visible container. Never add a full-width background, dark footer, or parent card around it.
- Keep the surface detached from screen edges with a transparent surrounding area.
- Use a translucent theme-aware tint, a restrained highlight rim, rounded clipping, and a soft shadow.
- Draw the page content before the navigation surface so the backdrop effect samples the content beneath it.
- Keep foreground icons and labels sharp; blur only the backdrop.
- Avoid excessive opacity, black frames, and decorative layers that reduce contrast.

## Verification
- Test light and dark themes, scrolling content behind the bar, API 30 fallback, and API 31+ blur.
- Confirm the blur is visibly sampling the app content behind the bar, not merely blurring the bar's own contents.
