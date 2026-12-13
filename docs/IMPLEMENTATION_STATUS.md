# PDG Racing — Implementation Status (Post-Upgrade)

**Project:** PDG Racing (`philipo618/PDG`)  
**Platform:** Native Android (Kotlin, Jetpack Compose Material 3, Google Filament `1.68.4`, Room v2, DataStore)  
**Orientation:** Landscape (`android:screenOrientation="sensorLandscape"`)  

---

## Feature Verification Matrix

| Feature / Subsystem | Status | Implementation Location | Notes & Verification |
| :--- | :--- | :--- | :--- |
| **14 Original GLB Assets** | Implemented & Unit-Verified | `app/src/main/assets/game/models/` & `game/config/asset_manifest.json` | Verified all 14 `.glb` files (`34,893,288` bytes) and `glTF` magic headers via `PdgCareerAndAssetsUnitTest`. |
| **Filament 3D Engine Host & Quality Tiers** | Implemented & Compiled (Visual Render Unverified in Container) | `game/rendering/FilamentEngineHost.kt` | Supports `LOW` (no shadows, dynamic res 0.70–0.85x), `MEDIUM` (PCF shadows, FXAA, dynamic res 0.85–1.0x), and `HIGH` (PCF shadows, FXAA, temporal dithering). |
| **Tanzanian 3x3 City World & Instancing** | Implemented & Compiled (Visual Render Unverified in Container) | `game/world/CityWorldLayout.kt`, `game/rendering/DrivingWorldScene.kt` | Uses `AssetLoader.createInstancedAsset` for 9 intersections, 36 road segments, buildings, petrol stations, 4 bus-stop shelters, 24 palm trees, street lights, traffic lights, and road signs. |
| **Arcade Vehicle Physics & Upgrades** | Implemented & Unit-Verified | `game/physics/ArcadeVehiclePhysics.kt` | Includes acceleration, braking, reverse, speed-dependent steering, handbrake drift scoring, nitro boost/recharge, fuel burn & petrol bay auto-refuel, AABB solid + AI traffic collisions, suspension pitch/roll, and `resetToNearestRoad()`. Verified in `PdgGameplayUnitTest`. |
| **Vehicle Rigging & Suspension Visuals** | Implemented & Compiled | `game/vehicle/VehicleController.kt`, `game/vehicle/VehicleCatalog.kt` | `Apex GT-R8` animates `Wheel_FL/FR/RL/RR` + `Steering_Wheel`. `Metro Angkot GT` & `Obsidian V8 SUV` are single-mesh GLBs without separate wheel nodes and animate chassis pitch/roll instead. |
| **Camera Modes** | Implemented & Compiled | `game/camera/CameraController.kt` | Supports `CHASE`, `CLOSE_CHASE`, and `HOOD` with speed/nitro FOV scaling and world-boundary clamping. |
| **Driving Controls (Arrows / Wheel / Tilt)** | Implemented & Compiled | `ui/components/DrivingHudOverlay.kt`, `game/controls/TiltSteeringSensor.kt` | Multi-touch press-and-hold arrows/pedals, interactive virtual steering wheel, accelerometer tilt sensor with lifecycle unregister, and pause/exit input resets. |
| **AI Left-Hand Traffic & Pedestrians** | Implemented & Unit-Verified (Visual Unverified) | `game/world/TrafficAndPedestrianSim.kt`, `game/rendering/DrivingWorldScene.kt` | Left-hand outer/inner loops, 10m headway spacing, simulated traffic signal phases, sidewalk pedestrians, and automatic fallback to `casual-man.glb` if `casual-walker.glb` fails decoding. |
| **5 Missions & Free Roam** | Implemented & Unit-Verified | `game/missions/MissionCatalog.kt`, `MissionManager.kt` | Free Roam + `Boulevard Sprint`, `Apex Intersection Duel`, `Angkot Commuter Run`, `Express Shop Courier`, `Intersection Drift Showdown` with checkpoints, timers, drift gate, and Bronze/Silver/Gold medals. |
| **Career, Garage & Anti-Exploit Rewards** | Implemented & Unit-Verified | `data/local/PdgDatabase.kt`, `CareerRepository.kt`, `ui/screens/GarageScreen.kt` | Room v2 persistence, 3D rotating vehicle showcase (`GarageShowcaseRenderer`), 4 upgrade stats (`Engine`, `Nitro`, `Handling`, `Braking`), and `rewardClaimedRank` anti-exploit payout logic. |
| **Menus, HUD, Results & Localization** | Implemented & Compiled | `ui/screens/*.kt`, `ui/StringsL10n.kt` | Splash, Main Menu (`Career`, `Free Roam`, `Garage`, `Missions`, `Settings`, `Exit`), Garage, Missions, Driving HUD (minimap, speedometer, pause, results), Settings (English & Kiswahili), and 3D Asset Library/Inspector. |
| **Procedural Audio Engine** | Implemented & Compiled (Audio Output Unverified in Container) | `game/audio/PdgAudioEngine.kt` | Real-time `AudioTrack` (`22050 Hz` mono) procedural synthesis for engine RPM harmonics, tire drift noise, nitro whoosh, collision thud, and mission/checkpoint chimes. Background music remains unimplemented until `.ogg` tracks are added. |
| **Online Multiplayer / Cloud Sync** | Not Implemented | — | Intentionally scoped as offline single-player. |
