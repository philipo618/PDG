# PDG Racing — Performance & Optimization Architecture Report

**Target Architecture:** Landscape Native Android (`minSdk = 26`, `compileSdk = 36`, Google Filament `1.68.4`).  
**Important Note:** Because this server container provides no GPU emulator or physical Android device, **runtime FPS, frame-time percentiles, and VRAM footprints are architectural design targets and have not yet been benchmarked on physical hardware**.

---

## 1. 3D Asset & GPU Optimization Strategies Implemented

### Geometry & Texture Instancing (`GlbAssetLoader.createInstancedAsset`)
- Modular urban props are loaded into CPU `ByteBuffer` once per unique `.glb` path on `Dispatchers.IO`, uploaded via Filament's `AssetLoader.createInstancedAsset(buffer, instances)`, and immediately freed from CPU source buffers via `asset.releaseSourceData()`.
- Instanced scene groups:
  - `road-intersection-4way.glb`: 9 instances (1 mesh/texture upload)
  - `road-segment.glb`: 36 instances (1 mesh/texture upload)
  - `small-retail-shop-building.glb`: 4 instances (1 upload)
  - `petrol-station.glb`: 2 instances (1 upload)
  - `bus-stop-shelter.glb`: 4 instances (1 upload)
  - `palm-tree.glb`: 16–24 instances depending on quality tier (1 upload)
  - `street-light.glb`: 8–16 instances depending on quality tier (1 upload)
  - `traffic-light.glb`: 6 instances (1 upload)
  - `traffic-sign-set.glb`: 0–6 instanced roadside signs (`HIGH`/`MEDIUM`; omitted on `LOW`), each isolating a single sign post & plate via node transforms without duplicating `.glb` assets.

### Lightweight Procedural Attachments & Failure Caching
- Single-mesh vehicles (`angkot-minivan.glb` & `black-suv.glb`) mount 4 shared lightweight procedural wheel discs (`< 4 KB` glTF buffer) and a low-poly **Daladala** roof route board without loading heavy external wheel packs.
- `DrivingWorldScene` records permanently failing `.glb` decoder paths (`failedAssetPaths`, such as `casual-walker.glb` on builds missing meshopt/KTX2 runtime decoders) so failing decoders are **never retried on subsequent frames** or spawn entries.

### Scalable Graphics Tiers (`FilamentEngineHost.applyQuality`)
- **LOW:** Disables shadow casting (`setShadowingEnabled(false)`), disables anti-aliasing (`AntiAliasing.NONE`) and dithering, enables Filament Dynamic Resolution (`0.70f..0.85f`), and omits `isLowDetailOptional` roadside props (outer perimeter palms, secondary street lights, and roadside traffic signs).
- **MEDIUM (Default):** Enables PCF directional shadows (`mapSize = 1024`, 2 cascades), `AntiAliasing.FXAA`, and adaptive Dynamic Resolution (`0.85f..1.0f`).
- **HIGH:** Enables PCF directional shadows (`mapSize = 2048`, `FXAA`, `TEMPORAL` dithering) at native `1.0x` resolution.

### Memory, Concurrency & Lifecycle Safety
- **Choreographer Callback Deduplication:** `GameEngine.start()`, `GarageShowcaseRenderer.onResume()`, and `AssetInspectorRenderer.onResume()` cancel any pending `FrameCallback` before scheduling, eliminating duplicate render/physics callbacks across pause/resume cycles.
- **Asset Release on Decoder Failure:** `GlbAssetLoader` releases partially created `FilamentAsset` native handles if `resourceLoader.loadResources(asset)` fails, and detaches/destroys showcase assets whenever switching garage/inspector models.
- **UI Recomposition Isolation:** `GameEngine` runs physics and camera updates at display vsync while throttling HUD `StateFlow` emissions to ~20 Hz (`50 ms`).

---

## 2. Recommended Next Benchmarking Steps on Physical Hardware
1. Profile `DrivingScreen` on a mid-tier Mali/Adreno Android device (`adb shell dumpsys gfxinfo`) across `LOW`, `MEDIUM`, and `HIGH` presets.
2. Verify `mid-engine-supercar.glb` (`108,814` triangles) frame times when player and rival supercars appear simultaneously in `Apex Intersection Duel`.
3. Consider Blender LOD1 decimation for `mid-engine-supercar.glb` if entry-level Mali GPUs dip below 30 FPS on `MEDIUM`.
