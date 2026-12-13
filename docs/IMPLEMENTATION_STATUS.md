# PDG Racing — Implementation Status (Physics, Realism & CI Overhaul)

**Project:** PDG Racing (`philipo618/PDG`)  
**Platform:** Native Android (Kotlin `2.2.21`, Jetpack Compose Material 3, Google Filament `1.68.4`, Room `2.7.1` v3, DataStore `1.1.7`)  
**Orientation:** Landscape (`android:screenOrientation="sensorLandscape"`, `shortEdges` cutout support)  
**Package ID:** `com.aistudio.pdgracing.xmkqvr`

---

## Feature Verification Matrix

| Feature / Subsystem | Status | Implementation Location | Notes & Verification |
| :--- | :--- | :--- | :--- |
| **14 Original GLB Assets** | Preserved & SHA-Verified | `app/src/main/assets/game/models/` & `docs/ASSET_SHA256_BASELINE.txt` | All 14 `.glb` binaries (`34,893,288` bytes) remain byte-identical (`14/14 OK` via `sha256sum -c`). |
| **Filament 3D Engine, Weather & Quality Tiers** | Implemented, Linted & Packaged (GPU Render Unverified in Container) | `game/rendering/FilamentEngineHost.kt`, `GlbAssetLoader.kt` | `LOW`/`MEDIUM`/`HIGH` tiers + `WeatherMode` (`CLEAR`, `CLOUDY`, `LIGHT_RAIN`), Choreographer guards, and failure cleanup. |
| **3x3 Tanzanian City World & Perimeter Barriers** | Implemented & Unit-Verified | `game/world/CityWorldLayout.kt`, `game/rendering/DrivingWorldScene.kt` | Measured OBB colliders for buildings/bus stops, cylinder colliders for all palms/street lights/traffic lights/signs, 36 concrete perimeter barriers + boundary walls indexed in `SpatialHashGrid`. |
| **Fixed-Timestep Physics, 2D SAT & Swept CCD** | Implemented & Unit-Verified | `game/physics/ArcadeVehiclePhysics.kt`, `CollisionDetector.kt`, `CollisionTypes.kt`, `SpatialHashGrid.kt`, `SurfaceMap.kt` | `1/120f` accumulator, `0.32m` swept CCD substeps, 3-iteration SAT solver (`OBB vs OBB/Cylinder/Capsule`), tangential wall sliding, mass-weighted vehicle impulses, surface grip (`ASPHALT`/`WET_ASPHALT`/`GRASS`/`SAND_DIRT`), `0.45s` brake-to-reverse dwell, directional damage & Petrol Bay repair. |
| **Paint Customization, PBR Finishes & Lighting** | Implemented & Unit-Verified (GPU Render Unverified) | `game/vehicle/VehicleCustomization.kt`, `VehicleMaterialStyler.kt`, `VehicleController.kt`, `GarageShowcaseRenderer.kt`, `GarageScreen.kt` | 11 paint colors × 4 PBR finishes (`METALLIC`, `GLOSS`, `MATTE`, `PEARL`), non-destructive material filtering, deterministic AI colors, emissive headlights/brake/reverse/turn pods, and live intersection signal lenses. |
| **Tire Effects & Damage VFX Pool** | Implemented & Unit-Verified | `game/rendering/TireEffectsPool.kt`, `GlbProceduralGeometry.kt` | Ring-buffered pool (`36` skid mark quads + `18` smoke/dust/damage puffs) for drifting, off-road dirt/grass plumes, and high-impulse crashes. |
| **On-Foot Character Exit / Entry** | Implemented & Unit-Verified (GPU Render Unverified) | `game/physics/ArcadeVehiclePhysics.kt`, `DrivingWorldScene.kt` | Stationary (`< 5 km/h`) exit/entry with `casual-man.glb`, `SpatialHashGrid` obstacle resolution, third-person follow camera, and 4.8m re-entry radius. |
| **Collision-Aware Camera System** | Implemented & Unit-Verified | `game/camera/CameraController.kt`, `CollisionDetector.kt` | `CHASE`, `CLOSE_CHASE`, `HOOD` + `raycastSegmentFraction` camera pull-in preventing geometry clipping. |
| **AI Left-Hand Traffic & Pedestrian Sidestep** | Implemented & Unit-Verified | `game/world/TrafficAndPedestrianSim.kt` | `SpatialHashGrid` obstacle resolution, `> 3.5s` stuck recovery, car-to-car soft separation, pedestrian proximity sidestep (`avoidShiftZ`), and `CapsuleShape` export. |
| **Responsive Landscape HUD & L10n** | Implemented, Linted & Unit-Verified | `MainActivity.kt`, `DrivingHudOverlay.kt`, `StringsL10n.kt`, `themes.xml` | `BoxWithConstraints` adaptive sizing, notch/cutout insets, dark launch theme, headlights, turn indicators, HP/damage tier bar, surface/weather pills, EN/SW localization. |
| **Room v3 Persistence & Career Progression** | Implemented & Unit-Verified | `data/local/PdgDatabase.kt`, `CareerRepository.kt`, `SettingsStore.kt` | Room v3 (`MIGRATION_2_3` non-destructive schema upgrade for per-vehicle paint/finish), `Mutex`-serialized rewards, persisted `WeatherMode`. |
| **Debug APK & Repaired GitHub Actions CI** | Implemented & Debug APK Verified Locally | `.github/workflows/android-debug.yml`, `app/build/outputs/apk/debug/app-debug.apk` | Upgraded `setup-android@v4` (`platforms;android-36`, `build-tools;36.0.0`, `platform-tools`, no `tools`), Node 24-ready actions. Local tests (`23/23`), lint (`0` errors), and Debug APK verified. |
| **Online Multiplayer / Cloud Sync** | Not Implemented | — | Intentionally scoped as offline single-player. |
