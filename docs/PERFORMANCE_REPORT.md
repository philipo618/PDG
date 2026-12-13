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
  - `traffic-sign-set.glb`: 0–4 instances depending on quality tier (1 upload)

### Scalable Graphics Tiers (`FilamentEngineHost.applyQuality`)
- **LOW:** Disables shadow casting (`setShadowingEnabled(false)`), disables anti-aliasing (`AntiAliasing.NONE`) and dithering, enables Filament Dynamic Resolution (`0.70f..0.85f`), and omits `isLowDetailOptional` roadside props (outer perimeter palms, secondary street lights, and decorative sign sets).
- **MEDIUM (Default):** Enables PCF directional shadows (`mapSize = 1024`, 2 cascades), `AntiAliasing.FXAA`, and adaptive Dynamic Resolution (`0.85f..1.0f`).
- **HIGH:** Enables PCF directional shadows (`mapSize = 2048` / `FXAA` + `TEMPORAL` dithering) at native `1.0x` resolution.

### Memory & Lifecycle Safety
- **Garage & Asset Inspector (`GarageShowcaseRenderer`, `AssetInspectorRenderer`):** Explicitly detach and call `loader.destroyAsset(prev)` whenever switching vehicles or assets so only one high-poly showcase vehicle is resident in GPU memory.
- **UI Recomposition Isolation:** `GameEngine` runs physics and Filament camera updates on `Choreographer.FrameCallback` at display vsync while throttling `DrivingHudTelemetry` emissions to Compose HUD to ~20 Hz (`50 ms` intervals).
- **Zero-Allocation Hot Paths:** Physics simulation (`ArcadeVehiclePhysics`) runs in pure Kotlin primitive math and updates entity transforms directly through `Engine.transformManager`.

---

## 2. Recommended Next Benchmarking Steps on Physical Hardware
1. Profile `DrivingScreen` on a mid-tier Mali/Adreno Android device (`adb shell dumpsys gfxinfo`) across `LOW`, `MEDIUM`, and `HIGH` presets.
2. Verify `mid-engine-supercar.glb` (`108,814` triangles) frame times when both player and rival supercars are visible simultaneously during `Apex Intersection Duel`.
3. Consider mesh simplification / LOD1 generation in Blender if mid-tier devices drop below 30 FPS on `MEDIUM` quality.
