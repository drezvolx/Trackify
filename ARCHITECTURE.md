# Trackify Architecture Blueprint

Trackify is built on a **Feature-First Modular Clean Architecture** designed for high scalability, testability, and strict separation of concerns.

## Layering

1. **Presentation (`:app`, `:feature:*`)**:
   - Built with Jetpack Compose, Material 3, and ViewModels exposing immutable `StateFlow<TrackifyUiState>`.
   - Adheres to modern iOS Cupertino Inset Grouped layout principles.
2. **Domain (`:core:domain`)**:
   - Pure Kotlin business rules (`TrackifyEngine`, `WageCalculator`, domain models). Zero Android SDK dependencies.
3. **Data (`:core:data`, `:core:database`)**:
   - Room Database v8, DAOs, `TrackifyRepository`, `AppPreferences`, and `DeviceLocationSource`.
4. **Performance (`:core:performance`)**:
   - `TrackifyGovernor` and frame health monitoring.

## Data Flow & State

- **Unidirectional Data Flow (UDF)**: State flows down; events flow up via typed callbacks.
- **Single Source of Truth (SSOT)**: Room and SharedPreferences govern state emission.
