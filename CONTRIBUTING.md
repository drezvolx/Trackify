# Contributing to Trackify

First off, thank you for taking the time to contribute! Trackify is an offline-first Android application designed for delivery drivers.

## Code of Conduct

By participating, you are expected to uphold our [Code of Conduct](CODE_OF_CONDUCT.md).

## Architecture & Design Guidelines

- **Feature-First Modular Architecture**: Code is split across core modules (`:core:designsystem`, `:core:model`, `:core:database`) and feature modules (`:feature:home`, `:feature:rekap`, `:feature:locations`, `:feature:notes`, `:feature:settings`).
- **Design System (Cupertino HIG)**: Strict adherence to the 14-token neutral monochrome palette (`colors.xml` / `TrackifyColors.kt`), Inter font, and Iconoir solid icons. No hardcoded colors or external typefaces.
- **Code Style**: Enforced by ktlint 1.8.0. All source code comments and documentation must be in **English**.

## Pull Request Process

1. Fork the repo and create your branch from `main`.
2. Ensure all **54+ unit tests** pass successfully.
3. Run the ktlint check and ensure zero lint errors.
4. Submit a pull request with a clear description of changes.
