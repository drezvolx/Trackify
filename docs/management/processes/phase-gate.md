# Phase Gate Checklist

Every significant change must pass the following verification checks **before** being committed and pushed to `main`.

1. **Backup**: Ensure working tree is clean or backup working files before major edits.
2. **CHANGELOG.md**: Record phase notes detailing additions, modifications, and verification results.
3. **ktlint 1.8.0**: Exit code `0` for all `*.kt` and `*.kts` files.
4. **Build and Tests**: Verify green build and unit tests:
   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest --no-configuration-cache --console=plain
   ```
5. **Unit Tests**: All unit tests must pass (`54+ unit tests passed`).
6. **Contract Grep**: Zero forbidden tokens: no cash on delivery tokens, legacy identifiers, direct `AlertDialog(`, subtext headers, manual theme toggles, direct Material3 buttons, hardcoded colors outside `colors.xml`, or spacing outside the 4/8/12/16/24 dp grid. `Scaffold(` is restricted strictly to `MainActivity.kt`.
7. **Device Smoke Test**: Install debug APK, test all 5 main tabs, verify core user flows, and ensure Logcat is free of `FATAL` or `AndroidRuntime` exceptions.
8. **Commit & Push**: Commit changes, push to `main`, and verify green CI `validate` status on GitHub Actions.

If any gate check fails, fix the issue and repeat from step 3. Do not bump version numbers or create tags before all checks pass and CI is green.
