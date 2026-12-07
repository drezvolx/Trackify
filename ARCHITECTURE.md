# Trackify Architecture

Trackify is an offline-first Android app built with Kotlin, Jetpack Compose, Room, and Hilt.

## Modules

- **`:app`**: UI screens (Home, Rekap, Locations, Notes, Settings), navigation, ViewModel, update/backup UI flows.
- **`:core:domain`**: Pure domain logic and models (`TrackifyEngine`, wage/period calculations, CSV/backup helpers).
- **`:core:data`**: Room database/DAOs, repository, preferences, and local data sources.
- **`:core:designsystem`**: Shared UI components, icons, and theme tokens.
- **`:core:performance`**: Startup/runtime performance helpers.

## Data Flow

- **UDF**: UI emits events -> ViewModel -> repository/domain -> state flows back to UI.
- **SSOT**: Room stores logs/locations/notes; preferences store lightweight settings/flags.

## Key Runtime Pieces

- **Room (current schema v11)**: Local persistence with explicit migrations.
- **Rust bridge (optional path)**: `TrackifyRustBridge` loads native `trackify_core` and dispatches selected pure logic calls; Kotlin fallback remains available.
- **Backup/Restore**: JSON export/import for logs, locations, notes, photos, and settings (with auto-backup support).
- **Update flow**: In-app GitHub release check and APK download/install flow.
