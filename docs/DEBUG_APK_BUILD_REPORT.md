# PDG Racing — Debug APK Build & Verification Report

**Build Target:** Debug APK ONLY (`:app:assembleDebug`)  
**Package ID:** `com.aistudio.pdgracing.xmkqvr`  
**Version:** `1.0.0` (`versionCode = 1`)  
**Timestamp (UTC):** `2026-12-13T21:18Z`  
**Git Commit SHA:** Unavailable in cloud container (`fatal: not a git repository` — workspace has no `.git` metadata)

---

## 1. Gradle Tasks Executed Locally

| Task | Outcome | Summary |
| :--- | :--- | :--- |
| `./gradlew --no-daemon --stacktrace :app:testDebugUnitTest` | **PASSED** | `14` unit tests run, `0` skipped, `0` failures, `0` errors |
| `./gradlew --no-daemon --stacktrace :app:lintDebug` | **PASSED** | `0` errors, `35` warnings (all 35 are AGP/library version update or launcher icon shape/location warnings; `0` Kotlin/XML code errors) |
| `./gradlew --no-daemon --stacktrace :app:assembleDebug` | **PASSED** | Full `app-debug.apk` built cleanly (`BUILD SUCCESSFUL`) |

---

## 2. Debug APK Artifact Metadata & Integrity Verification

| Check | Command | Verified Output |
| :--- | :--- | :--- |
| **Output Path** | `ls -lh app/build/outputs/apk/debug/app-debug.apk` | `app/build/outputs/apk/debug/app-debug.apk` |
| **Exact Byte Size** | `wc -c` | `84,201,064` bytes (~`81 MiB`) |
| **SHA-256 Digest** | `sha256sum` | `81c964418a439197b0027342e18183d18a83a341ae55c4be32829bfbb9e59b88` |
| **ZIP Archive Integrity** | `unzip -tq` | `No errors detected in compressed data of app/build/outputs/apk/debug/app-debug.apk.` |
| **Signature Verification** | `apksigner verify --verbose --print-certs` | `Verifies` (APK Signature Scheme v2: `true`, Signer #1: `CN=Android Debug, O=Android, C=US`, SHA-256: `f4f07044aac5291b79ba2b6238c9e25cb32761c554c1327b969b34e2bcc131bb`) |
| **Manifest / SDK Badging** | `aapt2 dump badging` | `package: name='com.aistudio.pdgracing.xmkqvr'`, `minSdkVersion:'26'`, `targetSdkVersion:'36'`, `compileSdkVersion:'36'`, `application-label:'PDG Racing'`, `application-debuggable`, `launchable-activity: name='com.example.MainActivity'` |

---

## 3. GitHub Actions Workflow Verification

- Workflow created at `.github/workflows/android-debug.yml`.
- Triggers on `push` (`main`), `pull_request` (`main`), and manual `workflow_dispatch`.
- Runs JDK 21 (`temurin`), Android SDK Platform `36`, Build-Tools `36.0.0`, Gradle `9.3.1` caching, self-healing Debug keystore check, `./gradlew --no-daemon --stacktrace clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`, APK ZIP/signature/`aapt2` checks, SHA-256 & `build-info.txt` generation, and uploads the `PDG-Racing-Debug-APK` artifact (`retention-days: 30`).
- **Execution Note:** Authored and structurally verified locally against the container's Gradle/SDK steps, **not yet triggered on a live remote GitHub Actions runner** because there is no Git remote push from this container.

---

## 4. Truthful Verification Boundary

- **Verified locally in container:** Full compilation, KSP codegen, unit tests (`14/14`), Android Lint (`0` errors), Debug APK packaging, ZIP integrity, APK v2 signature, and manifest metadata.
- **NOT verified in container:** Live rendering on an Android GPU/SurfaceView, touch feel, accelerometer tilt response, and `AudioTrack` speaker output (no emulator or physical Android device is available in this environment).
