# PhoneXray Agent Skills

These project-local skills are guidance for AI coding agents working on the native Android UI. Read the relevant skill before designing, implementing, or reviewing a screen.

## Installed skills

- **modern-jetpack-compose** — Compose state, component patterns, Material 3 design, accessibility, navigation, recomposition, and performance. Adapt all advice to this project's pinned stack.
- **android-ui-engineering** — production Compose architecture, theming, adaptive layouts, previews, and UI verification.
- **android-accessibility** — TalkBack, semantics, focus order, touch targets, contrast, and accessibility testing.
- **android-performance** — measure-first performance checks, recomposition, startup, jank, and APK size.
- **material3-expressive-phoneXray** — project-specific visual direction, motion, and design quality bar.

## Project compatibility
Always read the root AGENTS.md first. In particular, do not introduce Navigation 3, dependency upgrades, permissions, or third-party UI libraries as a side effect of applying a skill.

## Upstream attribution and licenses
- modern-jetpack-compose: adapted from https://github.com/anhvt52/jetpack-compose-skills (MIT; see its local LICENSE).
- android-ui-engineering, android-accessibility, android-performance: adapted from https://github.com/GuillemRoca/agent-skills-android (MIT; license copy is included under android-ui-engineering/LICENSE).
