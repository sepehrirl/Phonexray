# PhoneXray Promotional Video

A standalone Remotion project for a Persian-first vertical PhoneXray launch film.

## Output

- Composition: `PhoneXrayAd`
- Format: 1080 × 1920 (9:16)
- Frame rate: 30 fps
- Duration: 26 seconds
- Language: Persian-first, with the official English tagline
- Voiceover: none
- Audio: original procedural ambient bed and original synthesized UI effects

## Creative direction

A dark, high-contrast hardware-lab visual system using the actual PhoneXray green/black palette. The film opens with a question, reveals the device-inspection idea, introduces verified diagnostic categories, shows the report's source-aware approach, explains offline/no-root/no-account principles, introduces the optional online AI assistant, and ends with the official repository CTA.

## Accuracy guardrails

- No invented benchmark scores, device values, testimonials, prices, or download claims.
- The diagnostic UI panels are illustrative motion-design representations, not screenshots of a particular handset or a claim that every Android device exposes every metric.
- Core diagnostics are presented as offline and root-free; the optional AI assistant is explicitly labelled online and optional.
- The ad does not state that the app is already approved or available on a store.

## Run locally

Requires Node.js 22+.

```bash
npm install
npm run typecheck
npm run render
```

The render command creates original audio files, then writes:

`out/PhoneXray-Promo.mp4`

To preview in Remotion Studio:

```bash
npm run generate-audio
npx remotion studio src/index.ts
```

## GitHub Actions

The dedicated workflow is included in this PR. GitHub only starts pull_request workflows that already exist on the default branch, so this first PR will not trigger its newly added workflow by itself. After this workflow is merged into the default branch, later PR changes to this folder trigger the type-check + render job, and the workflow can also be started manually with workflow_dispatch.

## Source assets

The logo and Estedad font are loaded from the corresponding assets already present in the PhoneXray repository's main branch. If the brand assets are moved, update the URLs in `src/PhoneXrayAd.tsx`.
