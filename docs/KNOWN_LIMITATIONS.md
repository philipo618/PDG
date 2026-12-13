# PDG Racing — Known Limitations & Pre-Release Backlog

This document tracks every technical limitation, asset constraint, and unverified area in the current build.

---

## 1. Container Verification Boundary (No Physical Device / Emulator)
- **Limitation:** The cloud build environment has no Android Emulator, GPU display, or ADB bridge.
- **Impact:** All Kotlin code, Jetpack Compose UI, Room database schemas, DataStore preferences, and Filament `1.68.4` bindings compile cleanly (Debug + Release + LintVital + 9 JVM unit tests), but visual 3D alignment, touch responsiveness, accelerometer tilt calibration, audio output quality, and real-device frame rates have NOT been visually inspected on hardware yet.

## 2. 3D Asset Structural Constraints (Preserved Originals)
- **Single-Mesh Vehicles (`angkot-minivan.glb` & `black-suv.glb`):** Neither model contains separate wheel or steering-wheel child nodes (`Mesh` only). `VehicleController` documents this and animates chassis pitch/roll suspension instead of spinning wheels.
- **Compressed Pedestrian (`casual-walker.glb`):** Declares required glTF extensions `EXT_meshopt_compression`, `KHR_mesh_quantization`, and `KHR_texture_basisu` (`image/ktx2`). `DrivingWorldScene` wraps decoding safely and automatically falls back to `casual-man.glb` if Filament's runtime gltfio loader rejects the extensions on a device.
- **High-Poly Supercar (`mid-engine-supercar.glb`):** Contains `108,814` triangles. `LOW` quality preset reduces scene load via dynamic resolution and prop culling, but generating an explicit LOD1 supercar variant would further improve low-end GPU performance.

## 3. Audio & Music Limitations
- **Procedural PCM Audio (`PdgAudioEngine`):** Engine idle/acceleration/deceleration RPM harmonics, drift tire scrub, nitro whoosh, collision impacts, and checkpoint chimes are synthesized in real time via Android `AudioTrack` (`22,050 Hz` mono). While responsive and asset-free, procedural synthesis sounds less rich than sampled multi-loop automotive `.wav`/`.ogg` recordings.
- **Background Music:** No `.ogg` music files are bundled in `res/raw/` or `assets/`; the Music Volume slider in Settings displays an explicit notice that music tracks await licensed `.ogg` assets.

## 4. Gameplay & Scope Boundaries
- **Offline Single-Player Only:** No online multiplayer, cloud leaderboard, or Google Play Games Services integration is implemented.
- **Static Modular District:** The world is a compact 3x3 Tanzanian-inspired urban district (`41.8m` modular grid spacing) designed for mobile memory budgets rather than an unrestricted open-world city.
- **Robolectric Compose UI Tests:** Robolectric's runtime Maven Central download of `android-all-instrumented-16-robolectric-13921718-i7.jar` hit `HTTP 429` in the build container, so Compose UI screen interaction tests should be run on an Android Studio host or connected device.

## 5. Pre-Distribution Asset Licensing Check
- Before publishing a signed AAB/APK to Google Play, verify commercial licensing and attribution records in `docs/ASSET_LICENSES.md` for all 14 third-party `.glb` models imported into the original repository.
