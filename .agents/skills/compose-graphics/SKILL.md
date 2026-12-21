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
- Use `Modifier.backdropBlur` when the background behind a composable must be blurred.
- Do not use `Modifier.blur` as a substitute: it blurs the composable's own content, not the content behind it.
- Use `graphicsLayer { renderEffect = ... }` for effects on the layer's own rendered content.
- AGSL RuntimeShader effects require Android 13+ and must have a non-shader fallback.
- Backdrop blur is supported on Android 12+; unsupported devices must still render a legible translucent surface.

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
