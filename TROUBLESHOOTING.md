# Troubleshooting Guide

Common build and runtime issues when developing Trackify.

## 1. Gradle Sync / KSP Errors
- **Symptom**: Room/KSP compilation errors after dependency or schema changes.
- **Solution**: Use JDK 21, then run:

```powershell
.\gradlew.bat clean :app:assembleDebug --no-configuration-cache
```

## 2. ktlint Style Violations
- **Symptom**: CI fails in the `Ktlint check` step.
- **Solution**: Run ktlint with the same scope as CI:

```powershell
java -jar ktlint.jar '**/*.kt' '**/*.kts' '!backup*/**' '!trackify_fix/**' '!**/build/**' --format
```

## 3. Room Migration Crash
- **Symptom**: App crashes on startup with `Migration didn't properly handle ...`.
- **Solution**: Add/fix a Room migration for the schema change. Do not use destructive migration on upgrade.

## 4. Backup Restore Shows No Data
- **Symptom**: Restore completes but data does not appear, or file cannot be parsed.
- **Solution**: Verify the backup JSON is valid (not truncated/duplicated). Export a fresh backup after fixing and retry restore.

## 5. Release Workflow Signing Failure
- **Symptom**: GitHub Release build fails with missing keystore.
- **Solution**: Configure signing secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) or let the workflow use the debug-keystore fallback.

## 6. Missing Device Logs
- **Symptom**: Logcat filters hide useful app logs.
- **Solution**: Use logcat with package/tag filters and include `I` level (TPG/perf logs use info level).
