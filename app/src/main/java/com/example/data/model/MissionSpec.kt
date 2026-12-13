package com.example.data.model

import androidx.compose.runtime.Immutable

enum class MissionType {
    FREE_ROAM,
    TIME_TRIAL,
    STREET_RACE,
    SHUTTLE_PICKUP,
    COURIER_DELIVERY,
    DRIFT_SPEED
}

enum class MedalTier(val label: String, val rank: Int) {
    NONE("Uncompleted", 0),
    BRONZE("Bronze", 1),
    SILVER("Silver", 2),
    GOLD("Gold", 3)
}

@Immutable
data class CheckpointNode(
    val x: Float,
    val z: Float,
    val radius: Float = 5.5f,
    val label: String = ""
)

@Immutable
data class MissionSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: MissionType,
    val timeLimitSec: Float,
    val rewardCredits: Int,
    val goldTimeSec: Float,
    val silverTimeSec: Float,
    val targetScore: Int = 0,
    val spawnX: Float,
    val spawnZ: Float,
    val spawnYawDeg: Float,
    val recommendedVehicleId: String,
    val checkpoints: List<CheckpointNode>,
    val hasRivals: Boolean = false
)

object MissionCatalog {
    val FREE_ROAM = MissionSpec(
        id = "free_roam",
        title = "Open City Free Roam",
        subtitle = "Explore every avenue, hit drift combos, and refuel at Apex Petrol Bays.",
        type = MissionType.FREE_ROAM,
        timeLimitSec = 0f,
        rewardCredits = 0,
        goldTimeSec = 0f,
        silverTimeSec = 0f,
        spawnX = 0f,
        spawnZ = -18f,
        spawnYawDeg = 0f,
        recommendedVehicleId = VehicleCatalog.SUPER_CAR.id,
        checkpoints = emptyList()
    )

    val missions: List<MissionSpec> = listOf(
        MissionSpec(
            id = "coastal_sprint",
            title = "Boulevard Sprint",
            subtitle = "Blast through 8 glowing street checkpoints around the full city perimeter.",
            type = MissionType.TIME_TRIAL,
            timeLimitSec = 78f,
            rewardCredits = 1000,
            goldTimeSec = 42f,
            silverTimeSec = 56f,
            spawnX = 0f,
            spawnZ = -41.8f,
            spawnYawDeg = 90f,
            recommendedVehicleId = VehicleCatalog.SUPER_CAR.id,
            checkpoints = listOf(
                CheckpointNode(41.8f, -41.8f, 6.0f, "NE Corner"),
                CheckpointNode(41.8f, 0f, 6.0f, "East Avenue"),
                CheckpointNode(41.8f, 41.8f, 6.0f, "SE Corner"),
                CheckpointNode(0f, 41.8f, 6.0f, "South Strip"),
                CheckpointNode(-41.8f, 41.8f, 6.0f, "SW Plaza"),
                CheckpointNode(-41.8f, 0f, 6.0f, "West Boulevard"),
                CheckpointNode(-41.8f, -41.8f, 6.0f, "Petrol Corner"),
                CheckpointNode(0f, -41.8f, 6.5f, "Finish Gate")
            )
        ),
        MissionSpec(
            id = "midnight_apex_duel",
            title = "Apex Intersection Duel",
            subtitle = "Outrun rival street racers across a tight inner-city circuit.",
            type = MissionType.STREET_RACE,
            timeLimitSec = 95f,
            rewardCredits = 1600,
            goldTimeSec = 48f,
            silverTimeSec = 64f,
            spawnX = -41.8f,
            spawnZ = 0f,
            spawnYawDeg = 90f,
            recommendedVehicleId = VehicleCatalog.SUPER_CAR.id,
            hasRivals = true,
            checkpoints = listOf(
                CheckpointNode(0f, 0f, 6.0f, "Central Cross"),
                CheckpointNode(41.8f, 0f, 6.0f, "East Gate"),
                CheckpointNode(41.8f, -41.8f, 6.0f, "Retail Turn"),
                CheckpointNode(0f, -41.8f, 6.0f, "North Straight"),
                CheckpointNode(0f, 41.8f, 6.0f, "Grand Crossing"),
                CheckpointNode(-41.8f, 41.8f, 6.0f, "Transit Bend"),
                CheckpointNode(-41.8f, 0f, 6.5f, "Checkered Line")
            )
        ),
        MissionSpec(
            id = "angkot_express",
            title = "Angkot Commuter Run",
            subtitle = "Service all 4 bus-stop shelters across the district before rush hour ends.",
            type = MissionType.SHUTTLE_PICKUP,
            timeLimitSec = 85f,
            rewardCredits = 1200,
            goldTimeSec = 46f,
            silverTimeSec = 62f,
            spawnX = -20f,
            spawnZ = 0f,
            spawnYawDeg = 180f,
            recommendedVehicleId = VehicleCatalog.ANGKOT_MINIVAN.id,
            checkpoints = listOf(
                CheckpointNode(-16f, 36.2f, 6.5f, "Transit Shelter SW"),
                CheckpointNode(22f, 36.2f, 6.5f, "Downtown Stop SE"),
                CheckpointNode(22f, -36.2f, 6.5f, "Retail Strip Stop NE"),
                CheckpointNode(-16f, -36.2f, 6.5f, "Petrol Plaza Stop NW")
            )
        ),
        MissionSpec(
            id = "pitstop_courier",
            title = "Express Shop Courier",
            subtitle = "Deliver urgent parts from the Retail Strip to the Petrol Station & South Shops.",
            type = MissionType.COURIER_DELIVERY,
            timeLimitSec = 75f,
            rewardCredits = 1400,
            goldTimeSec = 40f,
            silverTimeSec = 55f,
            spawnX = 20f,
            spawnZ = -41.8f,
            spawnYawDeg = 270f,
            recommendedVehicleId = VehicleCatalog.BLACK_SUV.id,
            checkpoints = listOf(
                CheckpointNode(18f, -35.8f, 6.5f, "Retail Pickup"),
                CheckpointNode(-21f, -35.8f, 6.8f, "Petrol Station Bay"),
                CheckpointNode(-21f, 35.8f, 6.5f, "West Mini-Mart"),
                CheckpointNode(20f, 35.8f, 6.5f, "Final Drop-Off")
            )
        ),
        MissionSpec(
            id = "apex_drift_king",
            title = "Intersection Drift Showdown",
            subtitle = "Score 1,800 Drift Points around the 4-way plazas while hitting 4 speed gates.",
            type = MissionType.DRIFT_SPEED,
            timeLimitSec = 90f,
            rewardCredits = 1800,
            goldTimeSec = 50f,
            silverTimeSec = 68f,
            targetScore = 1800,
            spawnX = 0f,
            spawnZ = 0f,
            spawnYawDeg = 0f,
            recommendedVehicleId = VehicleCatalog.SUPER_CAR.id,
            checkpoints = listOf(
                CheckpointNode(0f, 41.8f, 6.2f, "South Drift Gate"),
                CheckpointNode(41.8f, 0f, 6.2f, "East Drift Gate"),
                CheckpointNode(0f, -41.8f, 6.2f, "North Drift Gate"),
                CheckpointNode(-41.8f, 0f, 6.2f, "Finish Gate")
            )
        )
    )

    fun byId(id: String): MissionSpec =
        if (id == FREE_ROAM.id) FREE_ROAM else missions.firstOrNull { it.id == id } ?: FREE_ROAM
}
