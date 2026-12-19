---
name: material3-expressive-phonexray
description: Use when improving the visual design, motion, theming, or interaction polish of PhoneXray's native Jetpack Compose screens.
---

# PhoneXray Material 3 Expressive UI Direction

## Goal
Make PhoneXray feel like a polished, trustworthy hardware-diagnostics app: technical, calm, precise, and distinctly branded. The UI should feel native to Android without looking like an unmodified component gallery.

## Visual language
- Preserve the established green + deep-black identity. Use green as a deliberate accent for active/healthy states, not as the color of every icon and surface.
- Establish a clear tonal hierarchy between background, elevated surfaces, outlines, and primary actions.
- Use MaterialTheme color, typography, and shape tokens. Avoid scattered literal colors, arbitrary corner radii, and repeated one-style cards.
- Use expressive shapes or tonal emphasis sparingly to distinguish primary diagnostic actions and important readings.
- Keep data-dense diagnostics scannable: strong metric value, concise label, readable unit, and a clear availability/status treatment.
- Distinguish AVAILABLE, UNAVAILABLE, RESTRICTED, UNSUPPORTED, and ERROR with text and iconography as well as color.
- Prefer meaningful whitespace and alignment over decorative gradients, glows, borders, or glass effects.
- Maintain excellent Persian typography, RTL alignment, and graceful handling of mixed Persian/Latin technical values.

## Motion and interaction
- Use subtle state transitions for loading completion, expanded details, tab changes, and refreshed readings.
- Prefer animate*AsState, AnimatedVisibility, and Transition APIs already available in the pinned Compose version.
- Motion must communicate a state change; no perpetual shimmer, bouncing, or animation that distracts from measurements.
- Keep interactions responsive, interruptible, and compatible with reduced-motion settings where practical.
- Preserve touch target sizes and clear pressed/focused/disabled states.

## Screen design workflow
1. Identify the user's main task on the screen and make its primary action visually obvious.
2. Audit the current screen before changing it; preserve working flows and diagnostic semantics.
3. Define/reuse tokens before introducing new colors, type styles, spacing, or shapes.
4. Compose reusable, stateless components with hoisted state and lifecycle-aware collection.
5. Design loading, empty, unavailable, restricted, and error states.
6. Verify Persian RTL, English LTR, light/dark/system themes, large font sizes, and narrow phone widths.
7. Add or update UI tests for meaningful behavior and accessibility semantics.
8. Compare screenshots before/after on the same device configuration; retain only changes that improve clarity and usability.

## Do not
- Do not upgrade Compose BOM or other dependencies just to access a newer expressive component.
- Do not introduce Navigation 3; this project uses Navigation Compose 2.
- Do not turn every section into an identical rounded card or every number into a giant statistic.
- Do not sacrifice readability for visual effects.
- Do not change diagnostic calculations, permission policy, or data sources during a visual redesign.
- Do not claim visual verification without screenshots or a real-device check.
