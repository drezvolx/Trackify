# Trackify Credits

This document lists the parties and components that make Trackify possible. A short version is shown in-app under
**Settings → Support → Credits & version**.

## Developer

- **Drezvolx** — project owner and developer.
  - GitHub: <https://github.com/drezvolx>
  - Discord: <https://discord.com/users/1182612195419369562>
  - Repository: <https://github.com/drezvolx/Trackify>

## Assets

- **Inter** — the only typeface used throughout the app (`inter_regular`, `inter_medium`, `inter_semibold`,
  `inter_bold`, `inter_extrabold`). Inter is distributed under the SIL Open Font License 1.1.
  - <https://github.com/rsms/inter>
- **Filled Lucide** — solid app icons (single-path, even-odd fill, `fill="currentColor"`). Filled Lucide is a
  community ISC-licensed derivative of Lucide and is **not** an official Lucide project.
  - <https://filledlucide.dev>
  - Lucide upstream: <https://lucide.dev>
- **App icon** — `trackify_alt_B`, a white-stroke mark on solid black (adaptive 108dp foreground + black
  background + monochrome).
- **QRIS** support image — supports Trackify development.

## Software components

- **Kotlin** and **Jetpack Compose** — language and UI toolkit.
- **Material 3** — design system, color, typography.
- **AndroidX** (Activity Compose, Core KTX, Lifecycle, Profile Installer) — Android foundation.
- **Room** — local persistence.
- **Hilt** — dependency injection.
- **Kotlin Coroutines and Flow** — concurrency and data streams.
- **JUnit** and **org.json** — unit testing and GitHub release payload parsing.

## Redesign

- Single **Inter** typeface; no other fonts.
- Solid **Filled Lucide** icons; no sharp/outline variants.
- Frosted-glass floating bottom bar (edge-to-edge, light tint + hairline + selected pill), inspired by Mochy-Music
  but without heavy backdrop blur.
- One color source: `colors.xml` + `TrackifyColors`; monochrome neutral palette; no hardcoded colors.

## App license

Trackify is released under the [GNU General Public License v3.0 (GPLv3)](../License.md). Copyright attribution remains included in copies or substantial portions of the software, and any derivative works or forks must remain open-source under the terms of GPLv3.

## Release links

The latest version is at <https://github.com/drezvolx/Trackify/releases>. The bell on Home checks that public
endpoint and only opens a browser; Trackify does not install updates automatically.
