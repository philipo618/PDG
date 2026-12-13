package com.example.game.world

data class WorldPropPlacement(
    val relativePath: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val scale: Float,
    val colliderHalfWidth: Float = 0f,
    val colliderHalfDepth: Float = 0f,
    val isLowDetailOptional: Boolean = false,
    val signNodePrefix: String? = null,
    val signLocalOffsetX: Float = 0f
)

data class TrafficRouteNode(val x: Float, val z: Float)

data class PedestrianRoute(
    val relativePath: String,
    val fallbackPath: String,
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
    const val GRID_STEP = 41.8f
    const val WORLD_LIMIT = 54.0f
    const val LEFT_LANE_OFFSET = 2.2f

    val intersectionCoords = listOf(-GRID_STEP, 0f, GRID_STEP)
    private val segmentOffsets = listOf(10.9f, 20.9f, 30.9f)

    val intersections: List<WorldPropPlacement> by lazy {
        buildList {
            for (ix in intersectionCoords) {
                for (iz in intersectionCoords) {
                    add(
                        WorldPropPlacement(
                            relativePath = "game/models/04_INTERSECTIONS/road-intersection-4way.glb",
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
            for (iz in intersectionCoords) {
                for (baseX in listOf(-GRID_STEP, 0f)) {
                    for (off in segmentOffsets) {
                        add(
                            WorldPropPlacement(
                                relativePath = "game/models/03_ROADS/road-segment.glb",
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
            for (ix in intersectionCoords) {
                for (baseZ in listOf(-GRID_STEP, 0f)) {
                    for (off in segmentOffsets) {
                        add(
                            WorldPropPlacement(
                                relativePath = "game/models/03_ROADS/road-segment.glb",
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

    val buildings: List<WorldPropPlacement> by lazy {
        listOf(
            WorldPropPlacement(
                relativePath = "game/models/13_PETROL_STATION/petrol-station.glb",
                x = -21f, y = 2.95f, z = -24f, yawDeg = 180f, scale = 5.4f,
                colliderHalfWidth = 4.5f, colliderHalfDepth = 3.8f
            ),
            WorldPropPlacement(
                relativePath = "game/models/05_BUILDINGS/small-retail-shop-building.glb",
                x = 17f, y = 2.95f, z = -22f, yawDeg = 180f, scale = 5.4f,
                colliderHalfWidth = 4.6f, colliderHalfDepth = 3.2f
            ),
            WorldPropPlacement(
                relativePath = "game/models/05_BUILDINGS/small-retail-shop-building.glb",
                x = 28f, y = 2.95f, z = -17f, yawDeg = 270f, scale = 5.0f,
                colliderHalfWidth = 3.2f, colliderHalfDepth = 4.4f
            ),
            WorldPropPlacement(
                relativePath = "game/models/05_BUILDINGS/small-retail-shop-building.glb",
                x = -22f, y = 2.95f, z = 21f, yawDeg = 0f, scale = 5.4f,
                colliderHalfWidth = 4.6f, colliderHalfDepth = 3.2f
            ),
            WorldPropPlacement(
                relativePath = "game/models/13_PETROL_STATION/petrol-station.glb",
                x = 21f, y = 2.95f, z = 18f, yawDeg = 0f, scale = 5.0f,
                colliderHalfWidth = 4.2f, colliderHalfDepth = 3.5f
            ),
            WorldPropPlacement(
                relativePath = "game/models/05_BUILDINGS/small-retail-shop-building.glb",
                x = 24f, y = 2.95f, z = 29f, yawDeg = 0f, scale = 5.2f,
                colliderHalfWidth = 4.5f, colliderHalfDepth = 3.2f
            )
        )
    }

    val busStops: List<WorldPropPlacement> by lazy {
        listOf(
            WorldPropPlacement("game/models/08_BUS_STOPS/bus-stop-shelter.glb", -16f, 1.85f, -34.8f, 180f, 2.1f, 1.8f, 1.2f),
            WorldPropPlacement("game/models/08_BUS_STOPS/bus-stop-shelter.glb", 22f, 1.85f, -34.8f, 180f, 2.1f, 1.8f, 1.2f),
            WorldPropPlacement("game/models/08_BUS_STOPS/bus-stop-shelter.glb", -16f, 1.85f, 34.8f, 0f, 2.1f, 1.8f, 1.2f),
            WorldPropPlacement("game/models/08_BUS_STOPS/bus-stop-shelter.glb", 22f, 1.85f, 34.8f, 0f, 2.1f, 1.8f, 1.2f)
        )
    }

    val palmTrees: List<WorldPropPlacement> by lazy {
        val spots = listOf(
            -32f to -32f, -10f to -32f, -32f to -10f, -10f to -10f,
            10f to -32f, 32f to -32f, 10f to -10f, 32f to -10f,
            -32f to 10f, -10f to 10f, -32f to 32f, -10f to 32f,
            10f to 10f, 32f to 10f, 10f to 32f, 32f to 32f,
            -49.5f to -24f, -49.5f to 24f, 49.5f to -24f, 49.5f to 24f,
            -24f to -49.5f, 24f to -49.5f, -24f to 49.5f, 24f to 49.5f
        )
        spots.mapIndexed { idx, (x, z) ->
            WorldPropPlacement(
                relativePath = "game/models/09_TREES/palm-tree.glb",
                x = x,
                y = 4.0f,
                z = z,
                yawDeg = (idx * 47f) % 360f,
                scale = 4.2f,
                colliderHalfWidth = 0.7f,
                colliderHalfDepth = 0.7f,
                isLowDetailOptional = idx >= 16
            )
        }
    }

    val streetLights: List<WorldPropPlacement> by lazy {
        buildList {
            for (x in listOf(-26f, -14f, 14f, 26f)) {
                add(WorldPropPlacement("game/models/07_STREET_LIGHTS/street-light.glb", x, 0.1f, -5.6f, 0f, 1.0f))
                add(WorldPropPlacement("game/models/07_STREET_LIGHTS/street-light.glb", x, 0.1f, 5.6f, 180f, 1.0f, isLowDetailOptional = true))
                add(WorldPropPlacement("game/models/07_STREET_LIGHTS/street-light.glb", x, 0.1f, -36.2f, 180f, 1.0f, isLowDetailOptional = true))
                add(WorldPropPlacement("game/models/07_STREET_LIGHTS/street-light.glb", x, 0.1f, 36.2f, 0f, 1.0f))
            }
        }
    }

    val trafficLights: List<WorldPropPlacement> by lazy {
        listOf(
            WorldPropPlacement("game/models/06_TRAFFIC_LIGHTS/traffic-light.glb", -5.8f, 0.1f, -5.8f, 45f, 1.05f),
            WorldPropPlacement("game/models/06_TRAFFIC_LIGHTS/traffic-light.glb", 5.8f, 0.1f, 5.8f, 225f, 1.05f),
            WorldPropPlacement("game/models/06_TRAFFIC_LIGHTS/traffic-light.glb", -5.8f, 0.1f, 36.0f, 45f, 1.05f),
            WorldPropPlacement("game/models/06_TRAFFIC_LIGHTS/traffic-light.glb", 36.0f, 0.1f, -5.8f, 225f, 1.05f),
            WorldPropPlacement("game/models/06_TRAFFIC_LIGHTS/traffic-light.glb", -36.0f, 0.1f, -36.0f, 45f, 1.05f),
            WorldPropPlacement("game/models/06_TRAFFIC_LIGHTS/traffic-light.glb", 36.0f, 0.1f, 36.0f, 225f, 1.05f)
        )
    }

    // Individual roadside signs isolated from traffic-sign-set.glb along left-hand approaches & crosswalks
    val trafficSigns: List<WorldPropPlacement> by lazy {
        listOf(
            // Yield signs on left-hand intersection approaches
            WorldPropPlacement("game/models/14_ROAD_SIGNS/traffic-sign-set.glb", 5.6f, 0.1f, -10.5f, 180f, 1.05f, isLowDetailOptional = true, signNodePrefix = "yield", signLocalOffsetX = 2.4f),
            WorldPropPlacement("game/models/14_ROAD_SIGNS/traffic-sign-set.glb", -5.6f, 0.1f, 10.5f, 0f, 1.05f, isLowDetailOptional = true, signNodePrefix = "yield", signLocalOffsetX = 2.4f),
            // Crossing sign beside pedestrian sidewalk routes
            WorldPropPlacement("game/models/14_ROAD_SIGNS/traffic-sign-set.glb", -11.5f, 0.1f, -35.8f, 270f, 1.05f, isLowDetailOptional = true, signNodePrefix = "crossing", signLocalOffsetX = 0f),
            WorldPropPlacement("game/models/14_ROAD_SIGNS/traffic-sign-set.glb", 11.5f, 0.1f, 35.8f, 90f, 1.05f, isLowDetailOptional = true, signNodePrefix = "crossing", signLocalOffsetX = 0f),
            // Speed 30 sign along retail strip & No Parking near Daladala bus stop
            WorldPropPlacement("game/models/14_ROAD_SIGNS/traffic-sign-set.glb", 13.5f, 0.1f, -35.8f, 270f, 1.05f, isLowDetailOptional = true, signNodePrefix = "speed30", signLocalOffsetX = 1.2f),
            WorldPropPlacement("game/models/14_ROAD_SIGNS/traffic-sign-set.glb", -19.5f, 0.1f, 35.8f, 90f, 1.05f, isLowDetailOptional = true, signNodePrefix = "noparking", signLocalOffsetX = -2.4f)
        )
    }

    val allSolidColliders: List<WorldPropPlacement> by lazy {
        buildings + busStops + palmTrees
    }

    val pedestrianRoutes: List<PedestrianRoute> = listOf(
        PedestrianRoute("game/models/02_CHARACTERS/casual-man.glb", "game/models/02_CHARACTERS/casual-man.glb", -28f, -33.5f, -12f, -33.5f, 1.4f, 1.0f, 90f),
        PedestrianRoute("game/models/02_CHARACTERS/casual-man.glb", "game/models/02_CHARACTERS/casual-man.glb", 12f, -33.5f, 30f, -33.5f, 1.5f, 1.0f, 90f),
        PedestrianRoute("game/models/02_CHARACTERS/casual-man.glb", "game/models/02_CHARACTERS/casual-man.glb", -28f, 33.5f, -12f, 33.5f, 1.3f, 1.0f, 90f),
        PedestrianRoute("game/models/12_PEDESTRIANS/casual-walker.glb", "game/models/02_CHARACTERS/casual-man.glb", 14f, 33.5f, 31f, 33.5f, 1.35f, 1.0f, 0f)
    )

    // Left-hand traffic outer perimeter loop (+X = left when heading +Z; +Z = left when heading -X)
    val leftHandOuterLoop: List<TrafficRouteNode> = listOf(
        TrafficRouteNode(39.6f, -39.6f),
        TrafficRouteNode(-39.6f, -39.6f),
        TrafficRouteNode(-39.6f, 39.6f),
        TrafficRouteNode(39.6f, 39.6f)
    )

    // Left-hand traffic inner district loop strictly aligned to left lanes
    val leftHandInnerLoop: List<TrafficRouteNode> = listOf(
        TrafficRouteNode(2.2f, -39.6f),   // heading +Z along x=0 -> left lane +2.2
        TrafficRouteNode(2.2f, 39.6f),    // turns +X along z=+41.8 -> left lane +39.6
        TrafficRouteNode(39.6f, 39.6f),   // turns -Z along x=+41.8 -> left lane +39.6
        TrafficRouteNode(39.6f, 2.2f),    // turns -X along z=0 -> left lane +2.2
        TrafficRouteNode(-39.6f, 2.2f),   // turns +Z along x=-41.8 -> left lane -39.6
        TrafficRouteNode(-39.6f, 39.6f),
        TrafficRouteNode(-2.2f, 39.6f),   // heading -Z along x=0 -> left lane -2.2
        TrafficRouteNode(-2.2f, -39.6f)
    )
}
