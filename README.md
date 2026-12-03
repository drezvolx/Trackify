# Trackify

[![CI](https://github.com/drezvolx/Trackify/actions/workflows/ci.yml/badge.svg)](https://github.com/drezvolx/Trackify/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/drezvolx/Trackify)](https://github.com/drezvolx/Trackify/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](License.md)

**Trackify** is an offline-first Android app for delivery drivers. Log daily packages, track earnings, save
customer locations, and keep field notes — all stored locally on the device. Internet is used only to open
Maps and check for the latest release.

## Core features

| Tab | What it does |
|---|---|
| **Home** | Today's status, packages carried/delivered, earnings, target, quick actions, update check. |
| **Summary** | Monthly stats, daily history, log editor, carryover, target, CSV export. |
| **Locations** | GPS points, accuracy and fix age, Maps navigation, photos, share location details. |
| **Notes** | Operational notes, pinning, templates, up to five photos per note, location links. |
| **Settings** | Rate, wage mode, target, reminder time, JSON backup/restore, QRIS support, credits. |

Primary navigation: `HOME → SUMMARY → LOCATIONS → NOTES`. Settings opens from the Home icon.

The UI follows the device locale (English or Indonesian). UI text uses Android string resources; English is the
default, Indonesian lives in `values-in`. Source code and comments are in English.

## Architecture

```text
app/                  Compose UI, navigation, ViewModel, GitHub release checker
core/domain/          data models, wage math, pure business rules
core/data/            Room (DB v8), repository, preferences, notification scheduling
baselineprofile/      baseline profile for cold start
docs/                 locked decisions, roadmap, credits, management guides
```

Stack: Kotlin · Jetpack Compose · Material 3 · MVVM · Coroutines & Flow · Hilt `2.60.1` · Room · R8 ·
Baseline Profile. Hilt must not be downgraded, and no new modules are added without a decision.

Design system: a single **Inter** typeface; solid **Filled Lucide** icons; one source of color in
`colors.xml` + `TrackifyColors`; a frosted-glass floating bottom bar; iOS-style minimal chrome.

## Building

Prerequisites: JDK 21, Android SDK platform 37, and the bundled Gradle wrapper.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

Style check (ktlint 1.8.0):

```powershell
java -jar ktlint-cli-1.8.0-all.jar '**/*.kt' '**/*.kts' \
  '!backup*/**' '!trackify_fix/**' '!**/build/**'
```

## Releases

Latest release: <https://github.com/drezvolx/Trackify/releases>. The bell on Home checks
`GET /repos/drezvolx/Trackify/releases/latest`, shows the version in a dialog, then opens the release page or
downloads the APK when available. **Trackify does not install updates automatically.**

Version bumps, tags, and publishing a release live in
[docs/management/processes/release-process.md](docs/management/processes/release-process.md). No version/tag/
release, DB schema, or backup bump happens without an explicit decision.

## Documentation

- [Documentation.md](Documentation.md) — project overview and feature details.
- [CHANGELOG.md](CHANGELOG.md) — per-phase notes and CI numbers.
- [docs/LOCKED_DECISIONS.md](docs/LOCKED_DECISIONS.md) — UI/build contract; read before changing code.
- [docs/FEATURE_ROADMAP.md](docs/FEATURE_ROADMAP.md) — phase status and detail.
- [docs/credits.md](docs/credits.md) — developer, font, and dependency credits.
- [docs/management/](docs/management/) — phase checklists, release process, release-note templates.

## Support

Developed by **Drezvolx** — <https://github.com/drezvolx> ·
<https://discord.com/users/1182612195419369562>. QRIS support is available in the Settings tab.

## License

Trackify is released under the [MIT License](License.md). Copyright attribution and license notice must remain
included in copies or substantial portions. The **Inter** font uses the SIL Open Font License 1.1; the **Filled
Lucide** icons are ISC-licensed. See [docs/credits.md](docs/credits.md).
