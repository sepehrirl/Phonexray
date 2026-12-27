---
name: phonexray-floating-glass-navigation
description: Product-specific acceptance criteria for PhoneXray's detached floating glass bottom navigation.
---

# PhoneXray Floating Glass Navigation

## Visual acceptance criteria
1. The bottom navigation is a single detached pill; no full-width footer, dark strip, parent surface, or extra frame may appear around it.
2. Transparent space remains visible between the pill and the screen edges.
3. The pill uses true backdrop blur where the platform supports it, plus a subtle translucent tint and thin light rim.
4. Icons and labels remain sharp and readable above the blurred backdrop.
5. The shadow is soft and belongs to the pill only.
6. The navigation surface must not cover the page's scrollable content.

## Motion acceptance criteria
1. One shared selection indicator glides between the six destinations.
2. The selected icon scales subtly and its tint changes smoothly.
3. Page changes use a short, restrained fade/slide transition.
4. Tapping the current destination does not restart an animation.
5. Tools remains selected for its nested destinations, including Settings & Privacy (destination 8).
6. AI screen hides the bottom navigation, preserving existing behavior.
7. RTL and LTR layouts both place the indicator under the correct item.
8. The pill is centered and constrained to a sensible maximum width on large screens.
9. Back from Settings & Privacy returns to More Tools, not Home.

## Release safety
- Implement on the existing feature branch and keep changes inside its pull request.
- Do not merge the pull request or modify the Myket-submitted release branch.
- Deliver only a debug APK for device testing until the user approves further changes.
