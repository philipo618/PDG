# PDG — Project Overview

## Identity
- **Project Name:** PDG
- **Genre:** Realistic 3D Mission-Based Car Racing & Urban Driving
- **Target Platform:** Native Android (Kotlin, Jetpack Compose, Material 3, Google Filament 3D)
- **Playable Mode:** Single-player offline-first (landscape driving gameplay; flexible menus/settings)
- **Setting:** Recognizable **Tanzanian urban streets** (two-lane paved avenues, 4-way intersections, sidewalks, small shops, petrol stations, daladala-style public transport, bus stops, palm trees, and pedestrians)

## Design Boundaries
- **Not a GTA-style sandbox:** PDG focuses on structured mission-based urban driving and street racing routes rather than open-world crime or unguided chaos.
- **No WebView / Three.js wrappers:** All rendering runs natively on the Android GPU via Google Filament (`filament-android` + `gltfio-android`).
- **Progressive Expansion:** This Phase 1 deliverable establishes the audited asset pipeline, organized directory hierarchy, decoupled rendering/physics interfaces, and verified Android Gradle foundation before building full racing gameplay.

## Long-Term Feature Targets (Phased)
1. Realistic 3D vehicles with steering, acceleration, braking, follow-cam, and alternate camera angles.
2. Modular Tanzanian urban road networks, intersections, working traffic signals, and localized road signage.
3. Mission-based checkpoints, time trials, commuter/courier objectives, and multi-vehicle progression.
4. Character exit/enter vehicle flow using the rigged `casual-man.glb` character (`Idle`, `Walk`, `Run`).
