# PDG Racing — Implementation Status (Pre-Debug APK Stabilized)

**Project:** PDG Racing (`philipo618/PDG`)  
**Platform:** Native Android (Kotlin `2.2.21`, Jetpack Compose Material 3, Google Filament `1.68.4`, Room `2.7.1`, DataStore `1.1.7`)  
**Orientation:** Landscape (`android:screenOrientation="sensorLandscape"`)  
**Package ID:** `com.aistudio.pdgracing.xmkqvr`

---

## Feature Verification Matrix

| Feature / Subsystem | Status | Implementation Location | Notes & Verification |
| :--- | :--- | :--- | :--- |
| **14 Original GLB Assets** | Implemented & Unit-Verified | `app/src/main/assets/game/models/` & `game/config/asset_manifest.json` | All 14 `.glb` binaries (`34,893,288` bytes) preserved unmodified; magic headers and sizes verified via `PdgCareerAndAssetsUnitTest`. |
| **Filament 3D Engine Host & Quality Tiers** | Implemented, Linted & Packaged (GPU Render Unverified in Container) | `game/rendering/FilamentEngineHost.kt`, `GlbAssetLoader.kt` | `LOW` / `MEDIUM` / `HIGH` tiers, Choreographer duplicate-callback guards, GLB header validation, and partial-asset cleanup on failure. |
| **Tanzanian 3x3 City World & Isolated Signage** | Implemented, Linted & Unit-Verified (GPU Render Unverified) | `game/world/CityWorldLayout.kt`, `game/rendering/DrivingWorldScene.kt` | Instanced 3×3 grid, 6 individually isolated roadside signs (`yield`, `crossing`, `speed30`, `noparking`), left-hand lane loops (`leftHandOuterLoop`, `leftHandInnerLoop`), and **Daladala** roof route signage. |
| **Arcade Vehicle Physics & Upgrades** | Implemented & Unit-Verified | `game/physics/ArcadeVehiclePhysics.kt` | Acceleration, braking, reverse, speed-dependent steering, drift scoring, nitro, petrol bay refuel, AABB + AI traffic collisions, suspension pitch/roll, and `resetToNearestRoad()`. |
| **Vehicle Wheel Animation & Rigging** | Implemented & Unit-Verified (GPU Render Unverified) | `game/vehicle/VehicleController.kt`, `WheelPoseCalculator.kt`, `GlbProceduralGeometry.kt` | `Apex GT-R8` animates rigged `Wheel_FL/FR/RL/RR` + `Steering_Wheel`. Single-mesh `Metro Angkot GT` & `Obsidian V8 SUV` mount 4 spinning/steerable procedural metallic spoke wheel caps via `WheelPoseCalculator`, plus Daladala roof route overlay. |
| **On-Foot Character Exit / Entry** | Implemented & Unit-Verified (GPU Render Unverified) | `game/physics/ArcadeVehiclePhysics.kt`, `DrivingWorldScene.kt`, `DrivingHudOverlay.kt` | Stationary (`< 5 km/h`) driver exit/entry with `casual-man.glb` (`Idle`/`Walk`/`Run` clips), collision push-out, third-person follow camera, and 4.8m re-entry radius gating. |
| **Camera Modes** | Implemented, Linted & Packaged | `game/camera/CameraController.kt` | Supports `CHASE`, `CLOSE_CHASE`, `HOOD`, plus on-foot third-person follow camera and garage/inspector turntable orbit. |
| **Driving Controls (Arrows / Wheel / Tilt)** | Implemented, Unit-Verified & Linted | `ui/components/DrivingHudOverlay.kt`, `game/controls/InputController.kt`, `TiltSteeringSensor.kt` | Touch buttons, virtual steering wheel, tilt steering, `DisposableEffect` gesture resets on dismiss/pause, and clamped axis resets. |
| **AI Left-Hand Traffic & Pedestrians** | Implemented & Unit-Verified (GPU Render Unverified) | `game/world/TrafficAndPedestrianSim.kt`, `DrivingWorldScene.kt` | Corrected left-hand inner/outer lane routes, Daladala roof boards on Angkot AI vans, cached permanent `.glb` decode failure guard, and automatic `casual-man.glb` fallback for `casual-walker.glb`. |
| **5 Missions & Free Roam** | Implemented & Unit-Verified | `game/missions/MissionCatalog.kt`, `MissionManager.kt` | Left-hand lane spawns, checkpoints, timers, 1,800-pt drift gate, rivals, and Bronze/Silver/Gold medals. |
| **Career, Garage & Anti-Exploit Rewards** | Implemented & Unit-Verified | `data/local/PdgDatabase.kt`, `CareerRepository.kt`, `GarageScreen.kt` | `Mutex`-serialized Room transactions preventing concurrent duplicate payouts, 3D rotating showcase, and 4 upgrade tiers. |
| **Menus, HUD, Results & Localization** | Implemented, Lint-Clean & Unit-Verified | `ui/screens/*.kt`, `ui/StringsL10n.kt` | Splash, Main Menu, Garage, Missions, Driving HUD (with Exit/Enter button), Settings (`English` / `Kiswahili`), and 3D Asset Inspector. |
| **Procedural Audio Engine** | Implemented & Packaged (Speaker Output Unverified in Container) | `game/audio/PdgAudioEngine.kt` | Synchronized `AudioTrack` lifecycle (`22050 Hz` mono) with clean cleanup on write failures, engine RPM harmonics, drift scrub, nitro whoosh, impact bursts, and mission/checkpoint chimes. Background music `.ogg` tracks remain unbundled. |
| **Debug APK Build & GitHub Actions CI** | Implemented & Debug APK Verified Locally | `.github/workflows/android-debug.yml`, `app/build/outputs/apk/debug/app-debug.apk` | Local `:app:testDebugUnitTest` (14/14), `:app:lintDebug` (0 errors), and `:app:assembleDebug` + `apksigner`/`aapt2` verified. CI workflow authored (awaiting remote GitHub runner execution). |
| **Online Multiplayer / Cloud Sync** | Not Implemented | — | Intentionally scoped as offline single-player. |
