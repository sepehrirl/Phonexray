# PhoneXray UI design skill adoption

This project uses a small, curated set of public agent-skill references as design-review guidance. The upstream skill files are not copied into this repository; links are retained for attribution and future review.

## Selected skills

1. **Android platform-native visual direction — [mobile-design-android](https://github.com/ivan-magda/mobile-design-skills/tree/main/mobile-design-android)**
   - Use Android-native Material guidance, deliberate shape and typography contrast, restrained motion, adaptive layouts, and accessible touch targets.
   - Apply selectively: PhoneXray currently uses a stable Material 3 dependency, so do not adopt APIs that require an unverified alpha dependency or a newer SDK.

2. **Brand-forward mobile screen design — [android-mobile-frontend-design](https://github.com/krutikJain/android-agent-skills/tree/main/skills/android-mobile-frontend-design)**
   - Improve hierarchy, spacing, visual rhythm, localization safety, RTL behavior, and overflow resilience.
   - Keep the PhoneXray identity: near-black surfaces, restrained diagnostic green, clear readings, and a calm technical tone.

3. **End-to-end mobile UX review — [mobile-ui-ux-designer](https://github.com/JeremyFaubert/Mobile-UI-UX-skill-for-agents)**
   - Review the user goal and information architecture before decoration.
   - Include loading, empty, error, and success states; TalkBack semantics; text scaling; and real-device verification.
   - Do not claim visual verification without rendered screenshots or device inspection.

## PhoneXray design decisions

- Keep the app native Kotlin + Jetpack Compose; no web wrapper or unnecessary UI framework.
- Make the device identity and the most useful diagnostic values easy to scan on the first screen.
- Prefer a small number of strong surfaces and clear content hierarchy over wrapping every value in an identical card.
- Use green for meaningful emphasis and available-state cues, not as decoration everywhere.
- Use a compact two-column metric layout on the overview screen while preserving readable labels and values.
- Preserve honest diagnostic statuses; visual polish must never make unavailable readings appear available.
- Design Persian RTL and English LTR layouts, longer translations, and larger text sizes as first-class cases.
- Keep interactive targets comfortably tappable and preserve screen-reader roles and labels.
- Add motion only when it communicates state or navigation; avoid decorative animation that harms clarity or performance.

## Review gates

- [ ] Overview screen communicates device identity and key readings immediately.
- [ ] Repeated metrics have a consistent but not monotonous hierarchy.
- [ ] Persian RTL and English LTR remain readable without clipping.
- [ ] Larger font settings do not overlap or hide critical values.
- [ ] Loading, unavailable, restricted, and error states remain visually distinct.
- [ ] Navigation and interactive controls remain accessible.
- [ ] Unit tests, Android Lint, and APK assembly pass.
- [ ] Final visual quality is checked on a real Android device before store screenshots are captured.

## Upstream references

- https://github.com/ivan-magda/mobile-design-skills
- https://github.com/krutikJain/android-agent-skills
- https://github.com/JeremyFaubert/Mobile-UI-UX-skill-for-agents


## Additional skills reviewed and applied (2026-12-18)

The following public skills were reviewed for the current implementation. Their guidance is applied selectively; upstream skill files are referenced rather than copied into this repository.

- [Material Design 3 UI/UX](https://github.com/skydashnet/material-design-3-ui-skill): semantic color roles, task-first hierarchy, responsive layouts, explicit UI states, accessibility, and anti-pattern checks.
- [Modern Jetpack Compose](https://github.com/anhvt52/jetpack-compose-skills): lifecycle-aware state collection, UDF/MVVM boundaries, stable state handling, semantics, and LazyList performance.
- [Mobile Design](https://github.com/RubenGlez/mobile-design): small-screen-first design, 48dp touch targets, readable contrast, localization, honest states, and resilient empty/error handling.

### Applied in this milestone

- Added semantic app tokens in `ui/theme/PhoneXrayTokens.kt`.
- Added shared Material 3 diagnostic header and reading-card components in `ui/components/DiagnosticComponents.kt`.
- Reused the shared reading component in display, hardware, and system diagnostic details.
- Reused the shared screen header in Sensor, Display, Battery, Hardware, and System screens.
- Changed screen state collection to `collectAsStateWithLifecycle()`.
- Preserved the selected bottom-navigation destination with `rememberSaveable`.
- Preserved Sensor Lab search text across configuration changes and added a clear-search recovery action for no-results state.

### Still required before design approval

- Verify contrast ratios for both themes with rendered screens.
- Test large font scaling, narrow width, and TalkBack on a real device.
- Review all icon-only actions and custom clickable surfaces.
- Inspect final screenshots from the actual app build; code review alone is not visual verification.
