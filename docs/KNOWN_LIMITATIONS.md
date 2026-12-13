# PDG Racing — Known Limitations & Pre-Release Backlog

This document tracks remaining technical limitations, unverified hardware areas, and out-of-scope features following the physics, realism, landscape UX, and CI/CD engineering overhaul.

---

## 1. Container Verification Boundary (No Physical Device / Emulator)
- **Limitation:** The cloud build environment has no Android Emulator, GPU display, or ADB bridge.
- **Impact:** All Kotlin code, Jetpack Compose UI, Room v3 database schema/migration (`MIGRATION_2_3`), DataStore preferences, unit tests (`23/23` pass), Android Lint (`0` errors), and Debug APK packaging/signing (`app/build/outputs/apk/debug/app-debug.apk`) succeeded, **but** live Filament 3D rendering, PBR paint visual appearance, lamp pod glow, skid/smoke visuals, touchscreen ergonomics, notch insets, accelerometer tilt calibration, and `AudioTrack` speaker output have NOT yet been executed on real Android hardware.

## 2. 3D Asset Structural Constraints (Original `.glb` Files Byte-Identical)
- **Single-Mesh Vehicles (`angkot-minivan.glb` & `black-suv.glb`):** Original `.glb` files remain unmodified (`sha256sum -c` 14/14 `OK`). `VehicleController` animates procedural wheel caps and mounts procedural headlight/brake/reverse/indicator pods without altering source `.glb` binaries. Single-mesh chassis materials limit how granularly bumper vs roof sub-parts can be masked when repainting.
- **Compressed Pedestrian (`casual-walker.glb`):** Declares `EXT_meshopt_compression`, `KHR_mesh_quantization`, and `KHR_texture_basisu` (`image/ktx2`). `DrivingWorldScene` caches permanent decoder failures cleanly and falls back to `casual-man.glb` with zero per-frame retries.
- **High-Poly Supercar (`mid-engine-supercar.glb`):** Contains `108,814` triangles (`LOW` tier applies dynamic resolution + prop culling, though no offline LOD1 mesh is bundled yet).

## 3. Audio & Music Limitations
- **Procedural PCM Audio (`PdgAudioEngine`):** Engine RPM harmonics, drift tire scrub, nitro whoosh, collision bursts, and checkpoint chimes are synthesized via `AudioTrack` (`22,050 Hz` mono). `PdgAudioEngine` is synchronized, though automotive realism relies on synthesis rather than recorded multi-layer engine samples.
- **Background Music:** No `.ogg` music files are bundled in `res/raw/` or `assets/`; Settings clearly notes that background music awaits licensed `.ogg` tracks.

## 4. Gameplay, CI & Environment Boundaries
- **GitHub Actions Remote Execution:** `.github/workflows/android-debug.yml` has been repaired (`setup-android@v4`, no `tools` package, Node 24-ready action majors) and mirrored locally, **but** awaits live execution on a GitHub-hosted `ubuntu-latest` runner upon pushing to `main`.
- **Offline Single-Player Only:** No online multiplayer, cloud leaderboard sync, Play Store release signing, or AAB packaging is part of this Debug APK deliverable.

## 5. Pre-Distribution Asset Licensing Check
- Before distributing a release APK/AAB publicly, verify commercial licensing and attribution records in `docs/ASSET_LICENSES.md` for all 14 third-party `.glb` models currently marked `Needs verification`.
