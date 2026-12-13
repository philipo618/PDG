package com.example.game.physics

import com.example.data.local.VehicleUnlockEntity
import com.example.game.controls.DrivingInputState
import com.example.game.vehicle.VehicleSpec
import com.example.game.world.CityWorldLayout
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class VehiclePhysicsState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vz: Float = 0f,
    val yawDeg: Float = 0f,
    val speedMs: Float = 0f,
    val speedKmh: Float = 0f,
    val gearLabel: String = "N",
    val rpmNorm: Float = 0.14f,
    val wheelSpinRad: Float = 0f,
    val steerVisualDeg: Float = 0f,
    val bodyPitchDeg: Float = 0f,
    val bodyRollDeg: Float = 0f,
    val nitroPercent: Float = 100f,
    val fuelPercent: Float = 100f,
    val isNitroActive: Boolean = false,
    val isDrifting: Boolean = false,
    val isRefueling: Boolean = false,
    val totalDistanceMeters: Float = 0f,
    val driftScore: Int = 0,
    val lastImpactIntensity: Float = 0f,
    val isOnFoot: Boolean = false,
    val charX: Float = 0f,
    val charZ: Float = 0f,
    val charYawDeg: Float = 0f,
    val charSpeedMs: Float = 0f,
    val charAnimTimeSec: Float = 0f,
    val isNearParkedVehicle: Boolean = true
)

data class TrafficCollider(
    val x: Float,
    val z: Float,
    val radius: Float = 2.0f
)

/**
 * Pure Kotlin arcade vehicle & character exit/entry physics model.
 * Strictly separated from Google Filament rendering; outputs spatial pose for SceneGraphManager.
 */
class ArcadeVehiclePhysics(
    private var vehicleSpec: VehicleSpec,
    private var upgrades: VehicleUnlockEntity = VehicleUnlockEntity(vehicleSpec.id, unlocked = true)
) {
    var state = VehiclePhysicsState()
        private set

    fun configure(spec: VehicleSpec, upgradeEntity: VehicleUnlockEntity?) {
        vehicleSpec = spec
        upgrades = upgradeEntity ?: VehicleUnlockEntity(spec.id, unlocked = true)
    }

    fun reset(
        spec: VehicleSpec = vehicleSpec,
        upgradeEntity: VehicleUnlockEntity? = upgrades,
        spawnX: Float = 2.2f,
        spawnZ: Float = -18f,
        yawDeg: Float = 0f
    ) {
        vehicleSpec = spec
        upgrades = upgradeEntity ?: VehicleUnlockEntity(spec.id, unlocked = true)
        state = VehiclePhysicsState(
            x = spawnX,
            z = spawnZ,
            yawDeg = yawDeg,
            nitroPercent = 100f,
            fuelPercent = 100f,
            isOnFoot = false,
            charX = spawnX,
            charZ = spawnZ,
            charYawDeg = yawDeg
        )
    }

    fun addNitro(amount: Float) {
        state = state.copy(nitroPercent = (state.nitroPercent + amount).coerceIn(0f, 100f))
    }

    fun canExitVehicle(): Boolean = !state.isOnFoot && state.speedKmh < 5.0f

    fun exitVehicle(): Boolean {
        if (!canExitVehicle()) return false
        val yawRad = Math.toRadians(state.yawDeg.toDouble()).toFloat()
        // Left driver door offset (+X in local frame when facing +Z)
        val leftX = cos(yawRad)
        val leftZ = -sin(yawRad)
        val spawnX = (state.x + leftX * 1.95f).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)
        val spawnZ = (state.z + leftZ * 1.95f).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)
        state = state.copy(
            vx = 0f,
            vz = 0f,
            speedMs = 0f,
            speedKmh = 0f,
            gearLabel = "P",
            isDrifting = false,
            isNitroActive = false,
            isOnFoot = true,
            charX = spawnX,
            charZ = spawnZ,
            charYawDeg = state.yawDeg,
            charSpeedMs = 0f,
            isNearParkedVehicle = true
        )
        return true
    }

    fun enterVehicle(): Boolean {
        if (!state.isOnFoot) return false
        val dist = hypot(state.charX - state.x, state.charZ - state.z)
        if (dist > 4.8f) return false
        state = state.copy(
            isOnFoot = false,
            charSpeedMs = 0f,
            gearLabel = "N",
            isNearParkedVehicle = true
        )
        return true
    }

    fun resetToNearestRoad() {
        val grid = CityWorldLayout.GRID_STEP
        val xs = listOf(-grid, 0f, grid)
        val zs = listOf(-grid, 0f, grid)
        val nearestX = xs.minByOrNull { abs(it - state.x) } ?: 0f
        val nearestZ = zs.minByOrNull { abs(it - state.z) } ?: 0f
        val dx = abs(nearestX - state.x)
        val dz = abs(nearestZ - state.z)
        val snapX: Float
        val snapZ: Float
        val snapYaw: Float
        if (dx <= dz) {
            snapX = nearestX + CityWorldLayout.LEFT_LANE_OFFSET
            snapZ = state.z.coerceIn(-grid, grid)
            snapYaw = 0f
        } else {
            snapX = state.x.coerceIn(-grid, grid)
            snapZ = nearestZ - CityWorldLayout.LEFT_LANE_OFFSET
            snapYaw = 90f
        }
        state = state.copy(
            x = snapX,
            z = snapZ,
            vx = 0f,
            vz = 0f,
            yawDeg = snapYaw,
            speedMs = 0f,
            speedKmh = 0f,
            gearLabel = "N",
            rpmNorm = 0.16f,
            bodyPitchDeg = 0f,
            bodyRollDeg = 0f,
            isDrifting = false,
            isNitroActive = false,
            lastImpactIntensity = 0f,
            isOnFoot = false,
            charX = snapX,
            charZ = snapZ,
            charYawDeg = snapYaw,
            charSpeedMs = 0f,
            isNearParkedVehicle = true
        )
    }

    fun step(
        dtRaw: Float,
        input: DrivingInputState,
        steeringSensitivity: Float = 1.0f,
        trafficColliders: List<TrafficCollider> = emptyList()
    ) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        if (state.isOnFoot) {
            stepCharacterOnFoot(dt, input, steeringSensitivity)
            return
        }

        val engineMult = 1f + (upgrades.engineLevel - 1) * 0.065f
        val accelMult = 1f + (upgrades.engineLevel - 1) * 0.09f
        val handlingMult = 1f + (upgrades.handlingLevel - 1) * 0.07f
        val brakingMult = 1f + (upgrades.brakingLevel - 1) * 0.085f
        val nitroMult = 1f + (upgrades.nitroLevel - 1) * 0.07f

        val nitroActive = input.nitro && state.nitroPercent > 1.5f && (input.throttle > 0.1f || state.speedMs > 4f)
        val effectiveNitroBoost = if (nitroActive) vehicleSpec.nitroPower * (0.94f + 0.06f * nitroMult) else 1f
        val fuelLimiter = if (state.fuelPercent <= 0.1f) 0.42f else 1.0f
        val maxSpeedMs = (vehicleSpec.maxSpeedKmh / 3.6f) * engineMult * effectiveNitroBoost * fuelLimiter

        val yawRad = Math.toRadians(state.yawDeg.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)

        var forwardSpeed = state.vx * fwdX + state.vz * fwdZ
        var lateralSpeed = state.vx * rightX + state.vz * rightZ

        val accelForce = vehicleSpec.acceleration * accelMult * (if (nitroActive) 1.55f else 1f) * fuelLimiter
        forwardSpeed += input.throttle * accelForce * dt

        if (input.brake > 0.05f) {
            if (forwardSpeed > 0.8f) {
                forwardSpeed = max(0f, forwardSpeed - input.brake * vehicleSpec.brakingPower * brakingMult * dt)
            } else {
                forwardSpeed = max(-14f, forwardSpeed - input.brake * 15f * dt)
            }
        }
        if (input.handbrake && abs(forwardSpeed) > 1.0f) {
            val dir = if (forwardSpeed >= 0f) 1f else -1f
            forwardSpeed = (abs(forwardSpeed) - 10f * dt).coerceAtLeast(0f) * dir
        }

        val rollingDrag = if (input.throttle < 0.05f && input.brake < 0.05f) 1.25f else 0.32f
        val aeroDrag = 0.0085f * abs(forwardSpeed)
        forwardSpeed *= max(0f, 1f - (rollingDrag + aeroDrag) * dt)
        forwardSpeed = forwardSpeed.coerceIn(-14f, maxSpeedMs)

        val lowSpeedAuthority = (abs(forwardSpeed) / 6.5f).coerceIn(0f, 1f)
        val highSpeedStabilizer = (1.0f - (abs(forwardSpeed) / 72f) * 0.30f).coerceIn(0.65f, 1f)
        val reverseFlip = if (forwardSpeed < -0.5f) -1f else 1f
        val driftTurnBoost = if (input.handbrake) 1.32f else 1.0f
        val yawDelta = input.steer * steeringSensitivity.coerceIn(0.5f, 1.6f) *
            vehicleSpec.handling * handlingMult * 46f *
            lowSpeedAuthority * highSpeedStabilizer * reverseFlip * driftTurnBoost * dt
        val newYaw = ((state.yawDeg - yawDelta) % 360f + 360f) % 360f

        val newRad = Math.toRadians(newYaw.toDouble()).toFloat()
        val nFwdX = sin(newRad)
        val nFwdZ = cos(newRad)
        val nRightX = cos(newRad)
        val nRightZ = -sin(newRad)

        val gripDecay = if (input.handbrake) 2.2f else 8.8f * vehicleSpec.driftGrip
        lateralSpeed *= max(0f, 1f - gripDecay * dt)

        var vx = nFwdX * forwardSpeed + nRightX * lateralSpeed
        var vz = nFwdZ * forwardSpeed + nRightZ * lateralSpeed
        var nextX = (state.x + vx * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)
        var nextZ = (state.z + vz * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)

        var maxImpact = 0f
        if (abs(state.x + vx * dt) > CityWorldLayout.WORLD_LIMIT) {
            maxImpact = max(maxImpact, (abs(vx) / 30f).coerceIn(0f, 1f))
            vx *= -0.35f
        }
        if (abs(state.z + vz * dt) > CityWorldLayout.WORLD_LIMIT) {
            maxImpact = max(maxImpact, (abs(vz) / 30f).coerceIn(0f, 1f))
            vz *= -0.35f
        }

        val carRadius = 1.65f
        for (prop in CityWorldLayout.allSolidColliders) {
            if (prop.colliderHalfWidth <= 0f || prop.colliderHalfDepth <= 0f) continue
            val minX = prop.x - prop.colliderHalfWidth - carRadius
            val maxX = prop.x + prop.colliderHalfWidth + carRadius
            val minZ = prop.z - prop.colliderHalfDepth - carRadius
            val maxZ = prop.z + prop.colliderHalfDepth + carRadius
            if (nextX in minX..maxX && nextZ in minZ..maxZ) {
                val penLeft = nextX - minX
                val penRight = maxX - nextX
                val penTop = nextZ - minZ
                val penBottom = maxZ - nextZ
                val minPen = minOf(penLeft, penRight, penTop, penBottom)
                val speedBefore = hypot(vx, vz)
                when (minPen) {
                    penLeft -> { nextX = minX; vx = min(0f, vx) * -0.35f; vz *= 0.65f }
                    penRight -> { nextX = maxX; vx = max(0f, vx) * -0.35f; vz *= 0.65f }
                    penTop -> { nextZ = minZ; vz = min(0f, vz) * -0.35f; vx *= 0.65f }
                    else -> { nextZ = maxZ; vz = max(0f, vz) * -0.35f; vx *= 0.65f }
                }
                if (speedBefore > 3f) {
                    maxImpact = max(maxImpact, (speedBefore / 35f).coerceIn(0.15f, 1f))
                }
            }
        }

        for (ai in trafficColliders) {
            val dx = nextX - ai.x
            val dz = nextZ - ai.z
            val dist = hypot(dx, dz)
            val minSep = carRadius + ai.radius
            if (dist < minSep && dist > 0.001f) {
                val nx = dx / dist
                val nz = dz / dist
                val overlap = minSep - dist
                nextX += nx * overlap
                nextZ += nz * overlap
                val speedBefore = hypot(vx, vz)
                vx = nx * max(4f, speedBefore * 0.42f)
                vz = nz * max(4f, speedBefore * 0.42f)
                if (speedBefore > 2.5f) {
                    maxImpact = max(maxImpact, (speedBefore / 30f).coerceIn(0.2f, 1f))
                }
            }
        }

        val speedMs = hypot(vx, vz)
        val speedKmh = speedMs * 3.6f
        val stepDist = hypot(nextX - state.x, nextZ - state.z)

        val isDrifting = (abs(lateralSpeed) > 3.2f || (input.handbrake && abs(input.steer) > 0.25f)) && speedMs > 7f
        val driftIncrement = if (isDrifting) ((abs(lateralSpeed) + speedMs * 0.2f) * 4.2f * dt).toInt().coerceAtLeast(1) else 0

        val nextNitro = if (nitroActive) {
            (state.nitroPercent - (24f / nitroMult) * dt).coerceAtLeast(0f)
        } else {
            val regen = (if (isDrifting) 11f else 2.2f) * nitroMult
            (state.nitroPercent + regen * dt).coerceAtMost(100f)
        }

        val inPetrolZone = CityWorldLayout.fuelZones.any { zone ->
            hypot(nextX - zone.x, nextZ - zone.z) <= zone.radius
        }
        val nextFuel = if (inPetrolZone) {
            (state.fuelPercent + 32f * dt).coerceAtMost(100f)
        } else {
            val burnRate = (0.14f + input.throttle * 0.24f + (if (nitroActive) 0.25f else 0f))
            (state.fuelPercent - burnRate * dt).coerceAtLeast(0f)
        }

        val gearLabel = when {
            forwardSpeed < -0.8f -> "R"
            speedKmh < 2.5f && input.throttle < 0.05f -> "N"
            speedKmh < 36f -> "1"
            speedKmh < 72f -> "2"
            speedKmh < 110f -> "3"
            speedKmh < 150f -> "4"
            speedKmh < 192f -> "5"
            else -> "6"
        }

        val gearFloor = when (gearLabel) {
            "1" -> 0f; "2" -> 30f; "3" -> 64f; "4" -> 102f; "5" -> 142f; "6" -> 180f; else -> 0f
        }
        val gearCeil = when (gearLabel) {
            "1" -> 40f; "2" -> 76f; "3" -> 114f; "4" -> 154f; "5" -> 196f; "6" -> 260f; else -> 40f
        }
        val rpmTarget = when (gearLabel) {
            "N" -> 0.16f + input.throttle * 0.45f
            "R" -> 0.28f + (speedKmh / 50f).coerceIn(0f, 0.55f)
            else -> (0.28f + ((speedKmh - gearFloor) / (gearCeil - gearFloor).coerceAtLeast(20f)) * 0.70f +
                (if (nitroActive) 0.10f else 0f)).coerceIn(0.20f, 0.99f)
        }
        val smoothRpm = state.rpmNorm + (rpmTarget - state.rpmNorm) * min(1f, 12f * dt)

        val targetSteer = -input.steer * 28f
        val steerVisual = state.steerVisualDeg + (targetSteer - state.steerVisualDeg) * min(1f, 11f * dt)
        val wheelSpin = (state.wheelSpinRad + (forwardSpeed / 0.34f) * dt) % (Math.PI.toFloat() * 2f)

        val targetPitch = if (input.brake > 0.1f && forwardSpeed > 2f) {
            3.2f * input.brake
        } else if (input.throttle > 0.1f) {
            -(1.9f * input.throttle + (if (nitroActive) 1.3f else 0f))
        } else 0f
        val targetRoll = -input.steer * (speedKmh / 140f).coerceIn(0f, 1f) * 3.8f
        val smoothPitch = state.bodyPitchDeg + (targetPitch - state.bodyPitchDeg) * min(1f, 8f * dt)
        val smoothRoll = state.bodyRollDeg + (targetRoll - state.bodyRollDeg) * min(1f, 8f * dt)

        state = state.copy(
            x = nextX,
            z = nextZ,
            vx = vx,
            vz = vz,
            yawDeg = newYaw,
            speedMs = speedMs,
            speedKmh = speedKmh,
            gearLabel = gearLabel,
            rpmNorm = smoothRpm,
            wheelSpinRad = wheelSpin,
            steerVisualDeg = steerVisual,
            bodyPitchDeg = smoothPitch,
            bodyRollDeg = smoothRoll,
            nitroPercent = nextNitro,
            fuelPercent = nextFuel,
            isNitroActive = nitroActive,
            isDrifting = isDrifting,
            isRefueling = inPetrolZone,
            totalDistanceMeters = state.totalDistanceMeters + stepDist,
            driftScore = state.driftScore + driftIncrement,
            lastImpactIntensity = maxImpact
        )
    }

    private fun stepCharacterOnFoot(
        dt: Float,
        input: DrivingInputState,
        steeringSensitivity: Float
    ) {
        val turnRate = 135f * steeringSensitivity.coerceIn(0.5f, 1.6f)
        val newYaw = ((state.charYawDeg - input.steer * turnRate * dt) % 360f + 360f) % 360f
        val yawRad = Math.toRadians(newYaw.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)

        val moveDir = when {
            input.throttle > 0.1f -> if (input.nitro) 4.4f else 2.2f
            input.brake > 0.1f -> -1.5f
            else -> 0f
        }
        var nextX = (state.charX + fwdX * moveDir * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)
        var nextZ = (state.charZ + fwdZ * moveDir * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)

        // Simple solid prop push-out
        val charRadius = 0.45f
        for (prop in CityWorldLayout.allSolidColliders) {
            if (prop.colliderHalfWidth <= 0f || prop.colliderHalfDepth <= 0f) continue
            val minX = prop.x - prop.colliderHalfWidth - charRadius
            val maxX = prop.x + prop.colliderHalfWidth + charRadius
            val minZ = prop.z - prop.colliderHalfDepth - charRadius
            val maxZ = prop.z + prop.colliderHalfDepth + charRadius
            if (nextX in minX..maxX && nextZ in minZ..maxZ) {
                val pL = nextX - minX
                val pR = maxX - nextX
                val pT = nextZ - minZ
                val pB = maxZ - nextZ
                when (minOf(pL, pR, pT, pB)) {
                    pL -> nextX = minX
                    pR -> nextX = maxX
                    pT -> nextZ = minZ
                    else -> nextZ = maxZ
                }
            }
        }

        val stepDist = hypot(nextX - state.charX, nextZ - state.charZ)
        val speed = abs(moveDir)
        val distToCar = hypot(nextX - state.x, nextZ - state.z)

        state = state.copy(
            charX = nextX,
            charZ = nextZ,
            charYawDeg = newYaw,
            charSpeedMs = speed,
            charAnimTimeSec = state.charAnimTimeSec + dt,
            totalDistanceMeters = state.totalDistanceMeters + stepDist,
            isNearParkedVehicle = distToCar <= 4.8f,
            rpmNorm = 0.12f,
            lastImpactIntensity = 0f
        )
    }
}
