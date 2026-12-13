# PDG Racing — Testing & Build Verification Report

**Verification Environment:** Linux build container (JDK 21, AGP `9.1.1`, Gradle `9.3.1`, `compileSdk = 36`).  
**Hardware Limitation:** No Android emulator, ADB bridge, or physical GPU display exists in this build container. Visual rendering, touchscreen feel, tilt sensor behavior, and `AudioTrack` speaker output were NOT executed on device.

---

## 1. Automated Build & Unit Test Results

| Check | Command / Tool | Outcome | Details |
| :--- | :--- | :--- | :--- |
| **Debug Compilation** | `compile_applet` | **PASSED** | Compiled all Kotlin sources, Compose UI screens, Filament `1.68.4` bindings, Room KSP codegen, and debug APK packaging. |
| **JVM Unit Test Suite** | `./gradlew :app:testDebugUnitTest` | **PASSED (9 / 9)** | `PdgGameplayUnitTest` (5 tests, 0 failures, 0 skipped) + `PdgCareerAndAssetsUnitTest` (4 tests, 0 failures, 0 skipped). |
| **Release APK & Lint** | `./gradlew :app:assembleRelease` | **PASSED** | Executed 49 tasks including `:app:lintVitalAnalyzeRelease`, `:app:lintVitalRelease`, ProGuard/R8 rule packaging, and `:app:packageRelease`. |

---

## 2. Automated Test Coverage Summary

### `PdgGameplayUnitTest` (5 tests)
- `physics accelerates, brakes, reverses, and applies engine upgrades` — Verified forward speed buildup, `engineLevel = 5` top-speed gain over stock, braking deceleration, and reverse gear (`R`).
- `nitro boost drains nitro and handbrake accumulates drift score` — Verified `nitroPercent` consumption and `driftScore` accumulation while drifting.
- `petrol bay refuels car and resetToNearestRoad recovers off-road car` — Verified fuel depletion, `isRefueling` trigger inside `CityWorldLayout.fuelZones`, and stuck-car road snapping.
- `mission manager tracks checkpoints, drift gate, and timeout failure` — Verified 8-checkpoint sprint completion, `timeLimitSec` failure, and `Intersection Drift Showdown` `1800` drift score gate.
- `traffic and pedestrian simulation stay bounded and yield near player` — Verified 4 AI traffic vehicles and 4 pedestrian routes stay clamped within `WORLD_LIMIT` (`54m`).

### `PdgCareerAndAssetsUnitTest` (4 tests)
- `asset manifest and all 14 glb binaries exist on disk with valid gltf headers` — Verified all 14 `.glb` files on disk match `asset_manifest.json` byte sizes (`34,893,288` bytes total) and `glTF` binary headers.
- `career repository handles unlocks, upgrades, and anti-exploit reward payouts` — Verified initial `$1500` credits, `Metro Angkot GT` ($1200) unlock, insufficient-credit guard for `$2200` SUV, Bronze payout (`$1000`), replay anti-exploit (`$0` duplicate Bronze), medal-tier upgrade payout (`+$500` on Gold), and Engine Lv.2 upgrade (`$450`).
- `procedural glb geometry builders produce valid little-endian gltf2 headers` — Verified `buildDiskPlinthGlb`, `buildBeaconCylinderGlb`, and `buildGroundPlaneGlb`.
- `localization returns non-empty English and Kiswahili UI labels` — Verified English and Kiswahili UI strings.

---

## 3. Robolectric Testing Limitation Note

- An initial `PdgRobolectricCujTest` using `RobolectricTestRunner` (`@Config(sdk = [36])`) failed before test execution because Maven Central returned `HTTP 429` when Robolectric attempted to download `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7.jar` at runtime in the build container.
- All business logic, asset integrity, and career persistence assertions were migrated into deterministic pure-JVM tests (`PdgGameplayUnitTest` & `PdgCareerAndAssetsUnitTest`) with an in-memory `FakePdgDao` so `./gradlew :app:testDebugUnitTest` executes reliably offline.
- On-device Compose UI interaction, Filament native JNI surface rendering, and sensor/audio hardware behavior remain to be tested on a physical Android device or Android Studio emulator.
