# Release Process Workflow

Releases are published after all phase tasks are completed and CI is green on the latest commit.

## 1. Version Bump

Update `defaultConfig` in `app/build.gradle.kts`:

```kotlin
versionCode = 6
versionName = "1.3.1"
```

Run local checks:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

Then commit and push to `main`.

## 2. Tag & GitHub Release

- Tag format: `v<versionName>` (example: `v1.3.1`).
- Pushing a `v*` tag triggers `.github/workflows/release.yml`.
- The workflow builds release/debug APKs and publishes a GitHub Release with generated notes.
- Do not move or delete historical tags unless there is an explicit release-fix reason.

## 3. Release Signing (GitHub Actions)

`app/build.gradle.kts` supports release signing properties:
- `MYAPP_RELEASE_STORE_FILE`
- `MYAPP_RELEASE_STORE_PASSWORD`
- `MYAPP_RELEASE_KEY_ALIAS`
- `MYAPP_RELEASE_KEY_PASSWORD`

Recommended GitHub Actions secrets:
- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

If signing secrets are not configured, the release workflow falls back to a debug keystore (installable, but not an official release signature).

## 4. Post-Release Verification

- Confirm the GitHub Release assets contain APK files.
- Verify latest release endpoint: `GET https://api.github.com/repos/drezvolx/Trackify/releases/latest`.
- Install/upgrade on a real device and confirm data is preserved.
- Verify in-app update check points to the new release.

## 5. Hotfix Procedure

For a hotfix: fix on `main`, run checks, bump patch version (example: `v1.3.2`), push, then create a new tag.
