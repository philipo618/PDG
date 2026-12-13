package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class VehicleSpec(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val assetPath: String,
    val price: Int,
    val maxSpeedKmh: Float,
    val acceleration: Float,
    val handling: Float,
    val nitroPower: Float,
    val driftGrip: Float,
    val modelScale: Float,
    val modelOffsetY: Float,
    val modelYawOffsetDeg: Float,
    val hasAnimatedWheels: Boolean
)

object VehicleCatalog {
    val SUPER_CAR = VehicleSpec(
        id = "mid_engine_supercar",
        name = "Apex GT-R8",
        category = "Mid-Engine Supercar",
        description = "Carbon-bodied street racer with clearcoat finish, rapid nitro surge, and razor-sharp apex grip.",
        assetPath = "models/mid-engine-supercar.glb",
        price = 0, // Starter flagship unlocked
        maxSpeedKmh = 218f,
        acceleration = 26f,
        handling = 2.9f,
        nitroPower = 1.48f,
        driftGrip = 0.88f,
        modelScale = 1.0f,
        modelOffsetY = 0.0f,
        modelYawOffsetDeg = 0f,
        hasAnimatedWheels = true
    )

    val BLACK_SUV = VehicleSpec(
        id = "black_suv",
        name = "Obsidian V8 SUV",
        category = "Executive Cruiser",
        description = "High-torque tactical utility vehicle built to muscle through intersection traffic and rough curbs.",
        assetPath = "models/black-suv.glb",
        price = 2200,
        maxSpeedKmh = 178f,
        acceleration = 21f,
        handling = 2.4f,
        nitroPower = 1.35f,
        driftGrip = 0.92f,
        modelScale = 2.35f,
        modelOffsetY = 0.98f,
        modelYawOffsetDeg = 0f,
        hasAnimatedWheels = false
    )

    val ANGKOT_MINIVAN = VehicleSpec(
        id = "angkot_minivan",
        name = "Metro Angkot GT",
        category = "Street Shuttle",
        description = "Nimble urban transit icon tuned for tight bus-stop runs, alleyway shortcuts, and long sideways drifts.",
        assetPath = "models/angkot-minivan.glb",
        price = 1200,
        maxSpeedKmh = 156f,
        acceleration = 19.5f,
        handling = 3.2f,
        nitroPower = 1.40f,
        driftGrip = 0.80f,
        modelScale = 2.15f,
        modelOffsetY = 0.98f,
        modelYawOffsetDeg = 0f,
        hasAnimatedWheels = false
    )

    val all: List<VehicleSpec> = listOf(SUPER_CAR, ANGKOT_MINIVAN, BLACK_SUV)

    fun byId(id: String): VehicleSpec = all.firstOrNull { it.id == id } ?: SUPER_CAR
}
