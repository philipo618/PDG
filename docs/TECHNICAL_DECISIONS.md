# PDG — Technical Decisions & Compatibility Log

## 1. Native Android Stack (AGP 9.1.1 + Built-in Kotlin + Jetpack Compose)
- **Decision:** Single-module Gradle Kotlin DSL project targeting `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, JDK 21, AGP `9.1.1`, and Gradle `9.3.1`.
- **Rationale:** AGP 9.1.x includes built-in Kotlin support (`org.jetbrains.kotlin.android` is omitted to avoid duplicate plugin conflicts), while `kotlin-compose` and `kotlin-serialization` plugins align with Kotlin `2.2.21`.

## 2. Google Filament Version Selection (`1.68.4` vs `1.81.2`)
- **Finding:** Testing `com.google.android.filament:*:1.81.2` failed `:app:checkDebugAarMetadata` because `1.81.2` requires `compileSdk >= 37`, whereas this environment provides `android-36`.
- **Decision:** Standardized on **Google Filament `1.68.4`** (`filament-android`, `filament-utils-android`, `gltfio-android`), which resolves cleanly from Maven Central against `compileSdk = 36` with no custom NDK or C++ build steps required.
- **API Note:** Filament `1.68.4` uses `UiHelper.RendererCallback` and `uiHelper.isReadyToRender` for `SurfaceView` lifecycle management, plus `UbershaderProvider` + `AssetLoader` + `ResourceLoader` for runtime `.glb` loading without requiring offline `.filamat` shader compilation.

## 3. Asset Compression & Decoder Compatibility (`casual-walker.glb`)
- **Finding:** Binary inspection revealed `casual-walker.glb` declares `extensionsRequired: ["EXT_meshopt_compression", "KHR_mesh_quantization", "KHR_texture_basisu"]` with `image/ktx2` textures.
- **Decision:** All `.glb` loads in `GlbAssetLoader` are wrapped in exception-safe `Result` blocks so that if any device or `gltfio` build lacks `meshopt` or `KTX2` runtime decoding, the engine logs the diagnostic without crashing and falls back cleanly.

## 4. World Scale & Pivot Normalization
- **Finding:** Assets from `Khronos glTF Blender I/O v5.2.39` (`road-segment.glb`, `road-intersection-4way.glb`, `street-light.glb`, `traffic-light.glb`, `traffic-sign-set.glb`) and `glTF-Transform` (`mid-engine-supercar.glb`, `casual-man.glb`) use real-world meter scale grounded near `y = 0`. In contrast, the 6 `pygltflib` assets (`angkot-minivan.glb`, `black-suv.glb`, `bus-stop-shelter.glb`, `palm-tree.glb`, `petrol-station.glb`, `small-retail-shop-building.glb`) are unit-normalized around `[-1, +1]` centered at `(0, 0, 0)`.
- **Decision:** Store per-asset `scaleMultiplier` and `pivotOffsetY` cleanly in `WorldEnvironmentManager` / `VehicleCatalog` rather than mutating the original `.glb` binary files during initialization.

## 5. Tanzanian Urban Localization Plan
- The imported `angkot-minivan.glb` represents an Indonesian *Angkot* van, and `traffic-sign-set.glb` / road markings use generic templates.
- Rather than treating them as finished Tanzanian assets, they are preserved unmodified in Phase 1 and flagged in `ASSET_INVENTORY.md` for Phase 3 **Daladala** livery retexturing, **left-hand driving** lane alignment, and East African signage updates.

## 6. Local-Only Persistence & Landscape Orientation
- Uses **Room** + **DataStore Preferences** exclusively for local career progress and user settings (zero cloud/Firebase/multiplayer backend in Phase 1).
- Driving sandbox routes prepare for **landscape** gameplay ergonomics (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE` toggleable on driving entry) while keeping the Foundation Hub and Asset Inspector responsive in both portrait and landscape.
