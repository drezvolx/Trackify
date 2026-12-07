# Trackify — Session Handoff Notes

> Updated: Dec 3, 2026. This summary enables seamless session handoffs.
> **Source of truth remains** `docs/LOCKED_DECISIONS.md` and `CHANGELOG.md`.

## 1. Current Status

- Latest commit: check `git log -1`. Recent Cupertino redesign & modular architecture changes recorded.
- Working tree clean. `main` pushed to `origin/main`.
- Version: `versionCode = 6`, `versionName = "1.3.1"`.
- **No new tags/releases** without explicit user instruction. Database remains v8.
- Architecture: **Feature-First Modular Architecture** (`:core:designsystem`, `:core:model`, `:core:database`, `:feature:home`, `:feature:rekap`, `:feature:locations`, `:feature:notes`, `:feature:settings`, `:app`).
- UI Style: **Modern iOS-Inspired Cupertino Style** (Large Title Header, Inset Grouped Lists, Translucent Frosted Glass, Iconoir Solid Icons).
- Testing: unit tests and CI validate passing (latest local smoke test + device launch verified).

## 2. Permanent Contracts

- Conversation language: **Indonesian**. Source code comments and Markdown documentation: **English**.
- Colors from `colors.xml` via `TrackifyColors.kt`. No hardcoded hex outside `colors.xml`.
- Font: Inter only. Icons: Iconoir solid.
- Bottom navigation order: `HOME, SUMMARY, LOCATIONS, NOTES`.
- Gate before commit: `CHANGELOG.md`, ktlint exit `0`, `:app:assembleDebug :app:testDebugUnitTest` green.
