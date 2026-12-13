# PDG Racing — Known Limitations & Pre-Release Backlog

This document tracks remaining technical limitations, unverified hardware areas, and out-of-scope features following the Pre-Debug APK stabilization pass.

---

## 1. Container Verification Boundary (No Physical Device / Emulator)
- **Limitation:** The cloud build environment has no Android Emulator, GPU display, or ADB bridge.
- **Impact:** All Kotlin code, Jetpack Compose UI, Room database schemas, DataStore preferences, unit tests (`14/14` pass), Android Lint (`0` errors), and Debug APK packaging/signing (`app/build/outputs/apk/debug/app-debug.apk`) succeeded, **but** live Filament 3D rendering, touchscreen driving feel, accelerometer tilt calibration, and `AudioTrack` speaker output have NOT yet been executed on a real Android device.

## 2. 3D Asset Structural Constraints (Original `.glb` Files Preserved)
- **Single-Mesh Vehicles (`angkot-minivan.glb` & `black-suv.glb`):** Neither `.glb` binary contains separate rigged wheel bones. `VehicleController` and `WheelPoseCalculator` mitigate this non-destructively by animating procedural spinning/steering metallic wheel caps at measured axle positions alongside chassis pitch/roll suspension, while keeping the original `.glb` binaries byte-identical.
- **Compressed Pedestrian (`casual-walker.glb`):** Declares `EXT_meshopt_compression`, `KHR_mesh_quantization`, and `KHR_texture_basisu` (`image/ktx2`). `DrivingWorldScene` caches permanently failed decoder paths on first failure and falls back to `casual-man.glb` cleanly without per-frame retries.
- **High-Poly Supercar (`mid-engine-supercar.glb`):** Contains `108,814` triangles (`LOW` tier applies dynamic resolution + prop culling, though no offline LOD1 mesh is bundled yet).

## 3. Audio & Music Limitations
- **Procedural PCM Audio (`PdgAudioEngine`):** Engine RPM harmonics, drift tire scrub, nitro whoosh, collision bursts, and checkpoint chimes are synthesized in real time via `AudioTrack` (`22,050 Hz` mono). `PdgAudioEngine` is thread-synchronized and releases dead tracks on error, though automotive realism relies on synthesis rather than recorded engine samples.
- **Background Music:** No `.ogg` music files are bundled in `res/raw/` or `assets/`; the Music Volume setting displays an explicit notice that music tracks await licensed `.ogg` audio files.

## 4. Gameplay, CI & Environment Boundaries
- **GitHub Actions Runner Execution:** `.github/workflows/android-debug.yml` is authored and matches verified local SDK/Gradle commands, but has not yet executed on a live remote GitHub Actions runner (`ubuntu-latest`) inside this offline build container.
- **Offline Single-Player Only:** No online multiplayer, cloud leaderboard sync, Play Store release signing, or AAB packaging is implemented in this Debug APK stage.
- **Robolectric Offline Cache:** `RobolectricTestRunner` UI harness tests hit `HTTP 429` fetching `android-all-instrumented` in this container and should be run in Android Studio or on device.

## 5. Pre-Distribution Asset Licensing Check
- Before distributing a release APK/AAB publicly, verify commercial licensing and attribution records in `docs/ASSET_LICENSES.md` for all 14 third-party `.glb` models currently marked `Needs verification`.
