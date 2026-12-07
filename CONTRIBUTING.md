# Contributing to Trackify

Thank you for contributing to Trackify.

## Code of Conduct

By participating, you are expected to uphold the [Code of Conduct](CODE_OF_CONDUCT.md).

## Development Guidelines

- **Architecture**: Keep changes aligned with the existing modular structure (`app`, `core/*`, feature UI packages).
- **UI**: Preserve the monochrome design system and existing navigation/behavior contracts unless the change is intentional and documented.
- **Code style**: Kotlin style is enforced by ktlint (`1.8.0` in CI). Keep code and docs in English.
- **Safety**: Do not add destructive data migrations. Backup/restore and Room schema changes must be migration-safe.

## Local Checks

```powershell
java -jar ktlint.jar '**/*.kt' '**/*.kts' '!backup*/**' '!trackify_fix/**' '!**/build/**'
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

CI also runs contract/theme guard checks before build/tests.

## Pull Request Process

1. Create a branch from `main`.
2. Keep changes focused and include verification notes.
3. Ensure local checks pass.
4. Open a pull request with a clear summary and test evidence.
