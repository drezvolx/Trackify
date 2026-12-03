# Release Process Workflow

Releases are published **after** all phase tasks are completed and CI is green on the latest commit.

## 1. Version Bump

Modify `defaultConfig` in `app/build.gradle.kts`:

```kotlin
versionCode = 5
versionName = "1.3.0"
```

Re-run the gate checks in [phase-gate.md](phase-gate.md), commit, and push to `main`.

## 2. Git Tag & GitHub Release

- Tag format follows `v<versionName>` (e.g., `v1.3.0`).
- Release title: `Trackify v1.3.0`.
- Target tag: commit containing the version bump with a green CI run.
- Description template: [release-notes.md](../templates/release-notes.md).
- Do not modify, move, or delete historical tags (`v1.0.0`, `v1.1.0`, `v1.1.1`, `v1.2.0`).

## 3. Post-Release Verification

- Verify latest release endpoint: `GET https://api.github.com/repos/drezvolx/Trackify/releases/latest`.
- Home screen bell notification displays the updated version and opens the GitHub release page.
- Settings support section displays the correct app version and Drezvolx author credits.

## 4. Hotfix Procedure

If a hotfix is required, create a fix commit on `main`, execute the phase gate, bump patch version (e.g., `v1.3.1`), and publish a new release tag.
