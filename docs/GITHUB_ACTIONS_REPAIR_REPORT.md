# PDG Racing — GitHub Actions CI/CD Repair Report

**Workflow File:** `.github/workflows/android-debug.yml`  
**Target Branch:** `main`  
**Output Artifact:** Debug APK ONLY (`PDG-Racing-Debug-APK`)

---

## 1. Root Cause of Prior Failure (Run `49165484654`)

1. **Deprecated `tools` SDK Package:**
   - Legacy `android-actions/setup-android@v3` or workflows requesting the obsolete `tools` SDK package fail on modern GitHub-hosted `ubuntu-latest` runners with `Failed to find package 'tools'` because Google replaced `tools` with `cmdline-tools` and explicit `platform-tools` / `build-tools;36.0.0` / `platforms;android-36`.
2. **Deprecated Node.js Action Majors:**
   - Older workflow action majors trigger Node 20 deprecation warnings on GitHub Actions moving toward Node 24 runners.

---

## 2. Implemented Fixes in `.github/workflows/android-debug.yml`

1. **Upgraded Action Versions (Node 24 Ready):**
   - `actions/checkout@v7`
   - `actions/setup-java@v5` (`temurin`, JDK `21`)
   - `android-actions/setup-android@v4`
   - `gradle/actions/setup-gradle@v6`
   - `actions/upload-artifact@v6`
2. **Explicit Modern Android SDK Packages:**
   - Requests strictly:
     - `platforms;android-36`
     - `build-tools;36.0.0`
     - `platform-tools`
   - No deprecated `tools` package is referenced anywhere in the workflow.
3. **Dynamic `sdkmanager` & SDK Path Verification Step:**
   - Verifies `$ANDROID_HOME` / `$ANDROID_SDK_ROOT`, locates `sdkmanager` dynamically under `$SDK_ROOT/cmdline-tools`, and confirms `platforms/android-36` and `build-tools/36.0.0` are installed before Gradle starts.
4. **Deterministic Build, Verification & Debug Artifact Upload:**
   - Ensures `./gradlew` is executable and reconstructs `debug.keystore` from `debug.keystore.base64` (or generates via `keytool`) if missing.
   - Runs `./gradlew --no-daemon --stacktrace clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`.
   - Verifies `app-debug.apk` with `unzip -tq`, `apksigner verify --verbose --print-certs`, and `aapt2 dump badging` (checking `com.aistudio.pdgracing.xmkqvr`, `minSdkVersion:'26'`, `targetSdkVersion:'36'`, `application-debuggable`).
   - Publishes `app-debug.apk`, `.sha256`, `build-info.txt`, lint reports, and JUnit XML reports in `PDG-Racing-Debug-APK`.

---

## 3. Execution Status Note

- All Gradle, `apksigner`, `aapt2`, and `unzip` commands mirrored by the workflow ran cleanly and passed inside this Linux build container.
- Actual execution on a live remote GitHub Actions runner (`ubuntu-latest`) could not be invoked from inside this offline container and awaits the next push to `main`.
