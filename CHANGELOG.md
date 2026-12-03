# Changelog

Trackify release notes and development history. Latest entries on top.

---

## Dec 3, 2026 — Modern iOS Cupertino Redesign, Feature-First Modular Architecture & Comprehensive Polish

Major architectural and UI overhaul across Trackify while preserving the neutral monochrome palette and data flows.

### Key Changes

- **Modern iOS Cupertino UI Redesign**: Redesigned visual hierarchy across all screens (*Home, Summary, Locations, Notes, Settings*) following Apple HIG / Cupertino style (Large Title Headers, Inset Grouped Lists with `18.dp` corner radius, thin dividers, and translucent frosted glass).
- **Feature-First Modular Architecture**: Restructured project into a highly scalable multi-module architecture: core modules (`:core:designsystem`, `:core:model`, `:core:database`) and feature modules (`:feature:home`, `:feature:rekap`, `:feature:locations`, `:feature:notes`, `:feature:settings`).
- **Iconoir Solid Icons**: Standardized all UI icons using Iconoir solid single-path vector assets.
- **Home Screen Enhancements**: Added yesterday carryover badge, target progress ring, quick note shortcuts, daily pace speedometer, quick date jump, and day-over-day comparison.
- **Complete Mojibake Elimination**: Thorough audit and elimination of non-ASCII characters across all Kotlin source files using safe Unicode escape sequences (`\u2039`, `\u203A`, `\u2022`, `\u2212`, `\u2197`).
- **Settings Navigation Fix**: Prevented `popBackStack()` from emptying the NavHost when returning from Settings.

### Verification

- ktlint `1.8.0` exit `0`; `:app:assembleDebug :app:testDebugUnitTest` green (**54 unit tests**).
- Verified on physical device and pushed to GitHub (`origin/main`).

---
