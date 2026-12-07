# Changelog

Trackify release notes and development history. Latest entries on top.

---

## Dec 7, 2026 - Trackify v1.3.1 UI Refresh, Backup/Update Improvements, and Rust Integration

Maintenance and feature-hardening release focused on UI polish, safer data handling, and release automation.

### Key Changes

- **UI refresh**: Updated Home, Rekap, Locations, Notes, Settings, onboarding, and update screens with a cleaner iOS-inspired monochrome layout (no navbar visual/behavior changes).
- **Backup improvements**: Added auto-backup to `Download/TrackifyBackup` (once per day, toggle in Settings) and fixed backup file writing to prevent corrupted/duplicated JSON output.
- **Restore/update flow**: Improved backup restore handling and added in-app APK download/install flow for updates (DownloadManager + install prompt).
- **Data safety**: Hardened Room migrations (safe path to v11) and removed destructive migration on upgrade; onboarding is shown only for new users.
- **Rust integration (non-UI logic)**: Added Kotlin <-> Rust JNI bridge and moved selected pure logic to Rust with Kotlin fallback (wage/period/chart/CSV/backup/note/location helpers).
- **Release workflow**: Fixed GitHub Release workflow APK path/signing setup and aligned setup actions with CI.

### Verification

- `:app:assembleDebug :app:testDebugUnitTest` passed locally.
- CI validate workflow passed.
- Smoke-tested on device (launch, DB open/migration, existing data visible, no fatal crash).

---

## Dec 4, 2026 — Trackify v1.3.0 Release, License Upgrade to GNU GPLv3 & Complete English Documentation Standard

Comprehensive feature update including strong copyleft licensing, Rust math engine integration, interactive task lists, universal auto-submit keyboard controls, and 100% English documentation standardization across the repository.

### Key Changes

- **GNU GPLv3 License Upgrade**: Upgraded application license from MIT to GNU General Public License v3.0 (GPLv3) to enforce strong copyleft protection, ensuring all derivative works and forks remain open-source with original copyright attribution (`dre (drezvolx)`).
- **100% English Documentation Standard**: Converted and standardized all Markdown documentation files (`Documentation.md`, `FEATURE_ROADMAP.md`, `report.md`, `docs/management/*`, etc.) to professional technical English.
- **Universal Auto-Submit & Keyboard Dismiss**: Keyboard IME `Done` action auto-submits input and dismisses software keyboard across Home, Locations, Spreadsheet, and Notes screens.
- **Interactive Note Task Checkboxes & Word Counter**: Interactive toggleable task checkboxes directly in note views and live word counter display in the note editor.
- **Native Rust Core Integration**: Embedded native Rust math crate (`trackify-core`) for high-performance wage calculation and geofence arrival proximity checks.
- **Version Bump**: Bumped application release version to `versionCode = 5`, `versionName = "1.3.0"`.

### Verification

- ktlint `1.8.0` exit `0`; `:app:assembleDebug :app:testDebugUnitTest` green (**56 unit tests passed**).
- Verified on physical device and prepared for GitHub release `v1.3.0`.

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
