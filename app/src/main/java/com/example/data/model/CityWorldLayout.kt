package com.example.data.model

data class WorldPropPlacement(
    val assetPath: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val scale: Float,
    val colliderHalfWidth: Float = 0f,
    val colliderHalfDepth: Float = 0f
)

data class TrafficRouteNode(val x: Float, val z: Float)

data class PedestrianRoute(
    val assetPath: String,
    val startX: Float,
    val startZ: Float,
    val endX: Float,
    val endZ: Float,
    val speed: Float,
    val scale: Float,
    val yawOffsetDeg: Float
)

data class FuelZone(val x: Float, val z: Float, val radius: Float)

object CityWorldLayout {
    // Grid spacing: 4-way intersection (-5.9..5.9) + 3 x 10m road-segment (-5..5) = 41.8m center-to-center
    const val GRID_STEP = 41.8f
    const val WORLD_LIMIT = 56f

    val intersectionCoords = listOf(-GRID_STEP, 0f, GRID_STEP)
    private val segmentOffsets = listOf(10.9f, 20.9f, 30.9f)

    val intersections: List<WorldPropPlacement> by lazy {
        buildList {
            for (ix in intersectionCoords) {
                for (iz in intersectionCoords) {
                    add(
                        WorldPropPlacement(
                            assetPath = "models/road-intersection-4way.glb",
                            x = ix,
                            y = 0f,
                            z = iz,
                            yawDeg = 0f,
                            scale = 1.0f
                        )
                    )
                }
            }
        }
    }

    val roadSegments: List<WorldPropPlacement> by lazy {
        buildList {
            // Horizontal (along X) segments between intersections
            for (iz in intersectionCoords) {
                for (baseX in listOf(-GRID_STEP, 0f)) {
                    for (off in segmentOffsets) {
                        add(
                            WorldPropPlacement(
                                assetPath = "models/road-segment.glb",
                                x = baseX + off,
                                y = 0f,
                                z = iz,
                                yawDeg = 0f,
                                scale = 1.0f
                            )
                        )
                    }
                }
            }
            // Vertical (along Z) segments between intersections (rotated 90 deg)
            for (ix in intersectionCoords) {
                for (baseZ in listOf(-GRID_STEP, 0f)) {
                    for (off in segmentOffsets) {
                        add(
                            WorldPropPlacement(
                                assetPath = "models/road-segment.glb",
                                x = ix,
                                y = 0f,
                                z = baseZ + off,
                                yawDeg = 90f,
                                scale = 1.0f
                            )
                        )
                    }
                }
            }
        }
    }

    val fuelZones = listOf(
        FuelZone(x = -21f, z = -31f, radius = 7.5f),
        FuelZone(x = 21f, z = 25f, radius = 7.5f)
    )

    // Buildings in the 4 inner city blocks ([-35.9..-5.9] and [5.9..35.9])
    val buildings: List<WorldPropPlacement> by lazy {
        listOf(
            // NW Block: Main Petrol Station Plaza
            WorldPropPlacement(
                assetPath = "models/petrol-station.glb",
                x = -21f,
                y = 2.95f,
                z = -24f,
                yawDeg = 180f,
                scale = 5.4f,
                colliderHalfWidth = 4.5f,
                colliderHalfDepth = 3.8f
            ),
            // NE Block: Retail Shop Strip
            WorldPropPlacement(
                assetPath = "models/small-retail-shop-building.glb",
                x = 17f,
                y = 2.95f,
                z = -22f,
                yawDeg = 180f,
                scale = 5.4f,
                colliderHalfWidth = 4.6f,
                colliderHalfDepth = 3.2f
            ),
            WorldPropPlacement(
                assetPath = "models/small-retail-shop-building.glb",
                x = 28f,
                y = 2.95f,
                z = -17f,
                yawDeg = 270f,
                scale = 5.0f,
                colliderHalfWidth = 3.2f,
                colliderHalfDepth = 4.4f
            ),
            // SW Block: Mini-Mart & Transit Plaza
            WorldPropPlacement(
                assetPath = "models/small-retail-shop-building.glb",
                x = -22f,
                y = 2.95f,
                z = 21f,
                yawDeg = 0f,
                scale = 5.4f,
                colliderHalfWidth = 4.6f,
                colliderHalfDepth = 3.2f
            ),
            // SE Block: Express Petrol + Corner Shop
            WorldPropPlacement(
                assetPath = "models/petrol-station.glb",
                x = 21f,
                y = 2.95f,
                z = 18f,
                yawDeg = 0f,
                scale = 5.0f,
                colliderHalfWidth = 4.2f,
                colliderHalfDepth = 3.5f
            ),
            WorldPropPlacement(
                assetPath = "models/small-retail-shop-building.glb",
                x = 24f,
                y = 2.95f,
                z = 29f,
                yawDeg = 0f,
                scale = 5.2f,
                colliderHalfWidth = 4.5f,
                colliderHalfDepth = 3.2f
            )
        )
    }

    val busStops: List<WorldPropPlacement> by lazy {
        listOf(
            WorldPropPlacement("models/bus-stop-shelter.glb", -16f, 1.85f, -34.8f, 180f, 2.1f, 1.8f, 1.2f),
            WorldPropPlacement("models/bus-stop-shelter.glb", 22f, 1.85f, -34.8f, 180f, 2.1f, 1.8f, 1.2f),
            WorldPropPlacement("models/bus-stop-shelter.glb", -16f, 1.85f, 34.8f, 0f, 2.1f, 1.8f, 1.2f),
            WorldPropPlacement("models/bus-stop-shelter.glb", 22f, 1.85f, 34.8f, 0f, 2.1f, 1.8f, 1.2f)
        )
    }

    val palmTrees: List<WorldPropPlacement> by lazy {
        val spots = listOf(
            -32f to -32f, -10f to -32f, -32f to -10f, -10f to -10f,
            10f to -32f, 32f to -32f, 10f to -10f, 32f to -10f,
            -32f to 10f, -10f to 10f, -32f to 32f, -10f to 32f,
            10f to 10f, 32f to 10f, 10f to 32f, 32f to 32f,
            // Outer coastal boulevard palms
            -50f to -25f, -50f to 25f, 50f to -25f, 50f to 25f,
            -25f to -50f, 25f to -50f, -25f to 50f, 25f to 50f
        )
        spots.mapIndexed { idx, (x, z) ->
            WorldPropPlacement(
                assetPath = "models/palm-tree.glb",
                x = x,
                y = 4.0f,
                z = z,
                yawDeg = (idx * 47f) % 360f,
                scale = 4.2f,
                colliderHalfWidth = 0.7f,
                colliderHalfDepth = 0.7f
            )
        }
    }

    val streetLights: List<WorldPropPlacement> by lazy {
        buildList {
            for (x in listOf(-26f, -14f, 14f, 26f)) {
                add(WorldPropPlacement("models/street-light.glb", x, 0.1f, -5.6f, 0f, 1.0f))
                add(WorldPropPlacement("models/street-light.glb", x, 0.1f, 5.6f, 180f, 1.0f))
                add(WorldPropPlacement("models/street-light.glb", x, 0.1f, -36.2f, 180f, 1.0f))
                add(WorldPropPlacement("models/street-light.glb", x, 0.1f, 36.2f, 0f, 1.0f))
            }
        }
    }

    val trafficLights: List<WorldPropPlacement> by lazy {
        listOf(
            WorldPropPlacement("models/traffic-light.glb", -5.8f, 0.1f, -5.8f, 45f, 1.05f),
            WorldPropPlacement("models/traffic-light.glb", 5.8f, 0.1f, 5.8f, 225f, 1.05f),
            WorldPropPlacement("models/traffic-light.glb", -5.8f, 0.1f, 36.0f, 45f, 1.05f),
            WorldPropPlacement("models/traffic-light.glb", 36.0f, 0.1f, -5.8f, 225f, 1.05f),
            WorldPropPlacement("models/traffic-light.glb", -36.0f, 0.1f, -36.0f, 45f, 1.05f),
            WorldPropPlacement("models/traffic-light.glb", 36.0f, 0.1f, 36.0f, 225f, 1.05f)
        )
    }

    val trafficSigns: List<WorldPropPlacement> by lazy {
        listOf(
            WorldPropPlacement("models/traffic-sign-set.glb", -7.5f, 0.1f, -15f, 90f, 1.1f),
            WorldPropPlacement("models/traffic-sign-set.glb", 7.5f, 0.1f, 15f, 270f, 1.1f),
            WorldPropPlacement("models/traffic-sign-set.glb", -15f, 0.1f, 7.5f, 0f, 1.1f),
            WorldPropPlacement("models/traffic-sign-set.glb", 15f, 0.1f, -7.5f, 180f, 1.1f)
        )
    }

    val allSolidColliders: List<WorldPropPlacement> by lazy {
        buildings + busStops + palmTrees
    }

    val pedestrianRoutes: List<PedestrianRoute> = listOf(
        PedestrianRoute("models/casual-man.glb", -28f, -33.5f, -12f, -33.5f, 1.4f, 1.0f, 90f),
        PedestrianRoute("models/casual-man.glb", 12f, -33.5f, 30f, -33.5f, 1.5f, 1.0f, 90f),
        PedestrianRoute("models/casual-man.glb", -28f, 33.5f, -12f, 33.5f, 1.3f, 1.0f, 90f),
        PedestrianRoute("models/casual-walker.glb", 14f, 33.5f, 31f, 33.5f, 1.35f, 1.0f, 0f)
    )

    // Outer loop route for AI traffic / rival vehicles
    val outerLoopWaypoints: List<TrafficRouteNode> = listOf(
        TrafficRouteNode(41.8f, -41.8f),
        TrafficRouteNode(41.8f, 41.8f),
        TrafficRouteNode(-41.8f, 41.8f),
        TrafficRouteNode(-41.8f, -41.8f)
    )

    val innerLoopWaypoints: List<TrafficRouteNode> = listOf(
        TrafficRouteNode(0f, -41.8f),
        TrafficRouteNode(41.8f, -41.8f),
        TrafficRouteNode(41.8f, 0f),
        TrafficRouteNode(0f, 0f),
        TrafficRouteNode(0f, 41.8f),
        TrafficRouteNode(-41.8f, 41.8f),
        TrafficRouteNode(-41.8f, 0f),
        TrafficRouteNode(0f, 0f)
    )
}
