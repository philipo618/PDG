package com.example.game.physics

import com.example.data.local.WeatherMode
import com.example.game.world.CityWorldLayout
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Classifies world (x, z) coordinates into drivable surface types so asphalt, wet rain asphalt,
 * city grass verges, and coastal sand shoulders produce distinct grip and rolling resistance.
 */
object SurfaceMap {
    private const val ROAD_HALF_WIDTH = 5.9f
    private const val ROAD_EXTENT = 47.7f
    private const val OUTER_SAND_LIMIT = 47.4f

    fun isOnRoadOrApron(x: Float, z: Float): Boolean {
        if (abs(x) <= ROAD_EXTENT && abs(z) <= ROAD_EXTENT) {
            for (coord in CityWorldLayout.intersectionCoords) {
                if (abs(x - coord) <= ROAD_HALF_WIDTH || abs(z - coord) <= ROAD_HALF_WIDTH) {
                    return true
                }
            }
        }
        for (zone in CityWorldLayout.fuelZones) {
            if (hypot(x - zone.x, z - zone.z) <= zone.radius + 2.5f) {
                return true
            }
        }
        return false
    }

    fun sampleSurface(x: Float, z: Float, weather: WeatherMode): RoadSurfaceType {
        if (isOnRoadOrApron(x, z)) {
            return if (weather == WeatherMode.LIGHT_RAIN) {
                RoadSurfaceType.WET_ASPHALT
            } else {
                RoadSurfaceType.ASPHALT
            }
        }
        if (abs(x) > OUTER_SAND_LIMIT || abs(z) > OUTER_SAND_LIMIT) {
            return RoadSurfaceType.SAND_DIRT
        }
        return RoadSurfaceType.GRASS
    }
}
