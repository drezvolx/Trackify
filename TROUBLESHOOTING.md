# Troubleshooting Guide

Common build and runtime issues when developing Trackify:

## 1. Gradle Sync / KSP Errors
- **Symptom**: Room database compilation or KSP annotation processor mismatch.
- **Solution**: Ensure JDK 21 is configured in Android Studio, then run `./gradlew clean build --no-configuration-cache`.

## 2. ktlint Style Violations
- **Symptom**: CI build fails due to style formatting.
- **Solution**: Run the ktlint formatter command:
  ```powershell
  java -jar ktlint-cli-1.8.0-all.jar '**/*.kt' '**/*.kts' --format
  ```

## 3. Missing Device Logs
- **Symptom**: Logcat shows no output or filters out debug priority.
- **Solution**: Trackify uses `Log.i` for TPG performance logging. Ensure your Logcat filter is not restricted.
