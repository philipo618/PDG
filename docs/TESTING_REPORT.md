# PDG Racing — Testing & Build Verification Report

**Verification Environment:** Linux build container (`JDK 21.0.13.1`, `AGP 9.1.1`, `Gradle 9.3.1`, `Kotlin 2.2.21`, `KSP 2.3.6`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).  
**Hardware Limitation:** No Android emulator, ADB bridge, GPU SurfaceView, or audio output hardware exists in this build container. Runtime 3D visuals, touch feel, tilt calibration, and `AudioTrack` output were NOT executed on device.

---

## 1. Automated Build, Test, Lint & APK Verification Results

| Check | Command | Outcome | Details |
| :--- | :--- | :--- | :--- |
| **JVM Unit Test Suite** | `./gradlew --no-daemon --stacktrace :app:testDebugUnitTest` | **PASSED (14 / 14)** | `PdgGameplayUnitTest` (`9` tests, `0` failures, `0` skipped) + `PdgCareerAndAssetsUnitTest` (`5` tests, `0` failures, `0` skipped) |
| **Android Debug Lint** | `./gradlew --no-daemon --stacktrace :app:lintDebug` | **PASSED (0 Errors)** | `0` errors, `35` warnings (dependency/AGP update notices and launcher icon resource notices; `0` Kotlin/Compose/XML errors) |
| **Debug APK Assembly** | `./gradlew --no-daemon --stacktrace :app:assembleDebug` | **PASSED** | Built `app/build/outputs/apk/debug/app-debug.apk` (`84,201,064` bytes) |
| **ZIP Archive Integrity** | `unzip -tq app/build/outputs/apk/debug/app-debug.apk` | **PASSED** | No errors detected in compressed archive |
| **APK Signature Check** | `apksigner verify --verbose --print-certs` | **PASSED** | Verified via APK Signature Scheme v2 (`CN=Android Debug, O=Android, C=US`, SHA-1 `23689c89...`) |
| **APK Manifest / Badging** | `aapt2 dump badging` | **PASSED** | Confirmed package `com.aistudio.pdgracing.xmkqvr`, `minSdkVersion:'26'`, `targetSdkVersion:'36'`, `application-debuggable`, label `PDG Racing` |

---

## 2. Baseline Lint Fix Record

- Before code stabilization, `./gradlew :app:lintDebug` failed with `1` error (`app/src/main/res/drawable/ic_launcher_background.xml:2 [ExtraText]`) and `39` warnings (including `DefaultLocale` in `MissionsScreen.kt`/`SettingsScreen.kt`, `UnusedResources` in `strings.xml`, and `ModifierParameter` in `DrivingHudOverlay.kt`).
- All code and resource errors/warnings were resolved; post-fix `:app:lintDebug` reports **0 errors**.

---

## 3. Automated Unit Test Coverage Summary

### `PdgGameplayUnitTest` (9 tests)
1. `physics accelerates, brakes, reverses, and applies engine upgrades`
2. `nitro boost drains nitro and handbrake accumulates drift score`
3. `petrol bay refuels car and resetToNearestRoad recovers off-road car`
4. `mission manager tracks checkpoints, drift gate, and timeout failure`
5. `traffic and pedestrian simulation stay bounded and yield near player`
6. `wheel pose calculator anchors procedural wheels across rotated chassis` — verifies 4 wheel poses rigidly match chassis translation/yaw/steering/spin across rotated headings.
7. `character exit and entry obey speed and proximity limits` — verifies `> 5 km/h` blocks exit, stationary exit activates on-foot walking, and `> 4.8m` blocks re-entry until back near the parked car.
8. `input controller clamps out of range values and resets cleanly` — verifies `throttle/brake/steer` clamping and full state zeroing on `reset()`.
9. `roadside signs use isolated prefixes and left hand inner loop starts on left lane` — verifies all `CityWorldLayout.trafficSigns` carry isolated `signNodePrefix` filters and left-hand inner-loop alignment.

### `PdgCareerAndAssetsUnitTest` (5 tests)
1. `asset manifest and all 14 glb binaries exist on disk with valid gltf headers` — confirms all 14 `.glb` binaries (`34,893,288` bytes) remain intact.
2. `career repository handles unlocks, upgrades, and anti-exploit reward payouts` — confirms unlock credits, anti-exploit replay guard, medal upgrades, and upgrade stat writes.
3. `procedural glb geometry builders produce valid little-endian gltf2 headers` — verifies `buildDiskPlinthGlb`, `buildBeaconCylinderGlb`, `buildGroundPlaneGlb`, `buildWheelDiscGlb`, and `buildDaladalaSignboardGlb`.
4. `localization returns non-empty English and Kiswahili UI labels` — includes `exitCar` / `enterCar` localization checks.
5. `default game settings and mission sequence chain stay consistent` — confirms `GameSettings` defaults and full 5-mission progression chain.

---

## 4. Robolectric & Physical Device Limitation Note

- `RobolectricTestRunner` (`@Config(sdk = [36])`) requires downloading `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7.jar` at test runtime if absent from the local Maven cache, which previously triggered Maven Central `HTTP 429` inside the container.
- Deterministic game physics, wheel math, mission logic, carrier/asset verification, and l10n are tested via fast offline JVM JUnit tests; Compose runtime gesture testing and live Filament GL rendering should be verified on a connected Android device or Android Studio emulator.
