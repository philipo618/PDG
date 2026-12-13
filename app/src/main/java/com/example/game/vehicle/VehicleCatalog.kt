package com.example.game.vehicle

import androidx.compose.runtime.Immutable

@Immutable
data class VehicleSpec(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val assetRelativePath: String,
    val price: Int,
    val maxSpeedKmh: Float,
    val acceleration: Float,
    val handling: Float,
    val brakingPower: Float,
    val nitroPower: Float,
    val driftGrip: Float,
    val modelScale: Float,
    val pivotOffsetY: Float,
    val hasRiggedWheels: Boolean,
    val wheelLimitationNote: String
)

object VehicleCatalog {
    val APEX_GT_R8 = VehicleSpec(
        id = "mid_engine_supercar",
        name = "Apex GT-R8",
        category = "Mid-Engine Supercar",
        description = "Carbon-bodied flagship racer with clearcoat finish, functional spinning wheels, and razor-sharp apex handling.",
        assetRelativePath = "game/models/01_CARS/mid-engine-supercar.glb",
        price = 0,
        maxSpeedKmh = 220f,
        acceleration = 26f,
        handling = 2.95f,
        brakingPower = 36f,
        nitroPower = 1.48f,
        driftGrip = 0.88f,
        modelScale = 1.0f,
        pivotOffsetY = 0.0f,
        hasRiggedWheels = true,
        wheelLimitationNote = "Supports separate Wheel_FL/FR/RL/RR and Steering_Wheel node animation."
    )

    val METRO_ANGKOT_GT = VehicleSpec(
        id = "angkot_minivan",
        name = "Metro Angkot GT",
        category = "Street Shuttle (Daladala Base)",
        description = "Nimble urban commuter tuned for tight bus-stop loops and controlled street drifts across Dar districts.",
        assetRelativePath = "game/models/10_PUBLIC_TRANSPORT/angkot-minivan.glb",
        price = 1200,
        maxSpeedKmh = 158f,
        acceleration = 19.5f,
        handling = 3.15f,
        brakingPower = 30f,
        nitroPower = 1.40f,
        driftGrip = 0.80f,
        modelScale = 2.15f,
        pivotOffsetY = 0.98f,
        hasRiggedWheels = false,
        wheelLimitationNote = "Single-mesh GLB without separate wheel nodes; uses chassis pitch/roll visual suspension."
    )

    val OBSIDIAN_V8_SUV = VehicleSpec(
        id = "black_suv",
        name = "Obsidian V8 SUV",
        category = "Executive Cruiser",
        description = "High-torque tactical utility cruiser built for heavy intersection stability and rapid courier runs.",
        assetRelativePath = "game/models/11_SECOND_VEHICLE/black-suv.glb",
        price = 2200,
        maxSpeedKmh = 180f,
        acceleration = 21.5f,
        handling = 2.45f,
        brakingPower = 32f,
        nitroPower = 1.36f,
        driftGrip = 0.92f,
        modelScale = 2.35f,
        pivotOffsetY = 0.98f,
        hasRiggedWheels = false,
        wheelLimitationNote = "Single-mesh GLB without separate wheel nodes; uses chassis pitch/roll visual suspension."
    )

    val all: List<VehicleSpec> = listOf(APEX_GT_R8, METRO_ANGKOT_GT, OBSIDIAN_V8_SUV)

    fun byId(id: String): VehicleSpec = all.firstOrNull { it.id == id } ?: APEX_GT_R8
}
