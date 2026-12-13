# PDG Racing — Testing & Build Verification Report

**Verification Environment:** Linux build container (`JDK 21.0.13.1`, `AGP 9.1.1`, `Gradle 9.3.1`, `Kotlin 2.2.21`, `KSP 2.3.6`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).  
**Hardware Limitation:** No Android emulator, ADB bridge, GPU SurfaceView, or audio output hardware exists in this build container. Runtime 3D visuals, touch feel, tilt calibration, and `AudioTrack` output were NOT executed on device.

---

## 1. Automated Build, Test, Lint & APK Verification Results

| Check | Command | Outcome | Details |
| :--- | :--- | :--- | :--- |
| **JVM Unit Test Suite** | `./gradlew --no-daemon --console=plain :app:testDebugUnitTest` | **PASSED (23 / 23)** | `PdgGameplayUnitTest` (`9`), `PdgCareerAndAssetsUnitTest` (`5`), `PdgCollisionAndOverhaulUnitTest` (`9`) — `0` skipped, `0` failures, `0` errors |
| **Android Debug Lint** | `./gradlew --no-daemon --console=plain :app:lintDebug` | **PASSED (0 Errors)** | `0` errors, `35` warnings (AGP/library version notices, `DiscouragedApi` `sensorLandscape` requirement, `ObsoleteSdkInt`, and launcher icon notices; `0` Kotlin/Compose errors) |
| **Debug APK Assembly** | `./gradlew --no-daemon --console=plain :app:assembleDebug` | **PASSED** | Built `app/build/outputs/apk/debug/app-debug.apk` (`84,201,132` bytes) |
| **GLB Baseline Integrity** | `sha256sum -c docs/ASSET_SHA256_BASELINE.txt` | **PASSED (14 / 14)** | All 14 original `.glb` binaries byte-identical |
| **ZIP Archive Integrity** | `unzip -tq app/build/outputs/apk/debug/app-debug.apk` | **PASSED** | No errors detected in compressed archive |
| **APK Signature Check** | `apksigner verify --verbose --print-certs` | **PASSED** | Verified via APK Signature Scheme v2 (`CN=Android Debug, O=Android, C=US`, SHA-1 `23689c892585d9c79ff12f1d697d6b9917abf923`) |
| **APK Manifest / Badging** | `aapt2 dump badging` | **PASSED** | Confirmed `com.aistudio.pdgracing.xmkqvr`, `minSdkVersion:'26'`, `targetSdkVersion:'36'`, `application-debuggable`, label `PDG Racing` |

---

## 2. Automated Unit Test Coverage Summary

### `PdgGameplayUnitTest` (9 tests)
1. `physics accelerates, brakes, reverses, and applies engine upgrades`
2. `nitro boost drains nitro and handbrake accumulates drift score`
3. `petrol bay refuels car and resetToNearestRoad recovers off-road car`
4. `mission manager tracks checkpoints, drift gate, and timeout failure`
5. `traffic and pedestrian simulation stay bounded and yield near player`
6. `wheel pose calculator anchors procedural wheels across rotated chassis`
7. `character exit and entry obey speed and proximity limits`
8. `input controller clamps out of range values and resets cleanly`
9. `roadside signs use isolated prefixes and left hand inner loop starts on left lane`

### `PdgCareerAndAssetsUnitTest` (5 tests)
1. `asset manifest and all 14 glb binaries exist on disk with valid gltf headers`
2. `career repository handles unlocks, upgrades, and anti-exploit reward payouts`
3. `procedural glb geometry builders produce valid little-endian gltf2 headers`
4. `localization returns non-empty English and Kiswahili UI labels`
5. `default game settings and mission sequence chain stay consistent`

### `PdgCollisionAndOverhaulUnitTest` (9 tests)
1. `swept ccd stops high speed supercar at barrier and rotated building without tunneling`
2. `sat obb vs obb and obb vs cylinder detect overlaps with outward normals`
3. `spatial hash grid covers all poles barriers and buildings and supports camera raycast`
4. `fixed timestep accumulator yields consistent kinematics across 60Hz and 30Hz`
5. `car to car collision transfers impulse, incurs damage, and petrol bay repairs health`
6. `surface physics differentiates asphalt, wet rain asphalt, grass, and coastal sand`
7. `pedestrian proximity avoidance sidesteps approaching vehicle`
8. `vehicle customization catalog, material styler predicate, and procedural glbs validate cleanly`
9. `room migration 2 to 3 executes alter table statements non destructively`

---

## 3. Offline Container Note (`RobolectricTestRunner`)

- Inside the offline sandbox, `RobolectricTestRunner` attempts to download `android-all-instrumented` over HTTP via `MavenArtifactFetcher` and fails. Therefore `PdgCollisionAndOverhaulUnitTest` validates `PdgDatabase.MIGRATION_2_3` using a pure-JVM `SupportSQLiteDatabase` `Proxy` that executes and verifies exact SQL `ALTER TABLE` statements (`2 -> 3`) offline and in CI with zero network dependency.
- Full Android UI/Filament runtime behavior still requires verification on an Android Studio emulator or physical device.
