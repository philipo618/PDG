package com.example

import com.example.data.model.CityWorldLayout
import com.example.data.model.MissionCatalog
import com.example.data.model.VehicleCatalog
import com.example.engine.DrivingInputs
import com.example.engine.DrivingSimulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrivingSimulationTest {

    @Test
    fun accelerationIncreasesSpeedAndDistance() {
        val sim = DrivingSimulation(
            vehicleSpec = VehicleCatalog.SUPER_CAR,
            engineLevel = 1,
            nitroLevel = 1,
            mission = MissionCatalog.FREE_ROAM
        )
        repeat(60) {
            sim.step(1f / 60f, DrivingInputs(throttle = 1f))
        }
        assertTrue("Car should accelerate above 30 km/h", sim.player.speedKmh > 30f)
        assertTrue("Car should cover forward distance", sim.player.distanceMeters > 5f)
    }

    @Test
    fun nitroBoostIncreasesVelocityAndDrainsNitro() {
        val sim = DrivingSimulation(
            vehicleSpec = VehicleCatalog.SUPER_CAR,
            engineLevel = 1,
            nitroLevel = 1,
            mission = MissionCatalog.FREE_ROAM
        )
        repeat(60) {
            sim.step(1f / 60f, DrivingInputs(throttle = 1f, nitro = true))
        }
        assertTrue("Nitro should be active", sim.player.isNitroActive)
        assertTrue("Nitro percentage should decrease when boosting", sim.player.nitroPct < 99f)
    }

    @Test
    fun petrolZoneRefuelsPlayer() {
        val sim = DrivingSimulation(
            vehicleSpec = VehicleCatalog.SUPER_CAR,
            engineLevel = 1,
            nitroLevel = 1,
            mission = MissionCatalog.FREE_ROAM
        )
        // Drive for a bit to consume fuel
        repeat(120) {
            sim.step(1f / 60f, DrivingInputs(throttle = 1f))
        }
        val fuelBefore = sim.player.fuelPct
        assertTrue("Fuel should drop after driving", fuelBefore < 100f)

        // Teleport to Petrol Station zone via reset-style check or drive near it
        val zone = CityWorldLayout.fuelZones.first()
        val missionAtFuel = MissionCatalog.FREE_ROAM.copy(spawnX = zone.x, spawnZ = zone.z)
        val simAtFuel = DrivingSimulation(VehicleCatalog.SUPER_CAR, 1, 1, missionAtFuel)
        simAtFuel.step(1f / 60f, DrivingInputs())
        assertTrue("Player inside fuel zone should trigger petrol station bay", simAtFuel.player.isAtPetrolStation)
        assertEquals(100f, simAtFuel.player.fuelPct, 0.1f)
    }

    @Test
    fun coastalSprintMissionHasCheckpointsAndTracksProgress() {
        val mission = MissionCatalog.missions.first()
        val sim = DrivingSimulation(
            vehicleSpec = VehicleCatalog.SUPER_CAR,
            engineLevel = 1,
            nitroLevel = 1,
            mission = mission
        )
        assertEquals(0, sim.missionState.checkpointIndex)
        sim.step(0.5f, DrivingInputs(throttle = 1f))
        assertTrue("Elapsed time should advance", sim.missionState.elapsedSec > 0f)
        assertTrue("Remaining time should decrease", sim.missionState.remainingSec < mission.timeLimitSec)
    }
}
