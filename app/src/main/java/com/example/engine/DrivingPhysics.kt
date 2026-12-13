package com.example.engine

import com.example.data.model.CityWorldLayout
import com.example.data.model.MissionSpec
import com.example.data.model.MissionType
import com.example.data.model.PedestrianRoute
import com.example.data.model.TrafficRouteNode
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class DrivingInputs(
    val throttle: Float = 0f,     // 0..1
    val brake: Float = 0f,        // 0..1
    val steer: Float = 0f,        // -1 (left) .. +1 (right)
    val nitro: Boolean = false,
    val handbrake: Boolean = false
)

data class PlayerTelemetry(
    val x: Float = 0f,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vz: Float = 0f,
    val yawDeg: Float = 0f,
    val speedKmh: Float = 0f,
    val speedMs: Float = 0f,
    val rpmNormalized: Float = 0.15f,
    val gear: String = "N",
    val nitroPct: Float = 100f,
    val fuelPct: Float = 100f,
    val isDrifting: Boolean = false,
    val isNitroActive: Boolean = false,
    val isAtPetrolStation: Boolean = false,
    val currentDriftPoints: Int = 0,
    val totalDriftScore: Int = 0,
    val distanceMeters: Float = 0f,
    val wheelSpinRad: Float = 0f,
    val steerVisualDeg: Float = 0f,
    val bodyRollDeg: Float = 0f
)

data class AiCarState(
    val id: String,
    val assetPath: String,
    val scale: Float,
    val offsetY: Float,
    val waypoints: List<TrafficRouteNode>,
    var waypointIdx: Int,
    var x: Float,
    var z: Float,
    var yawDeg: Float,
    val targetSpeedMs: Float
)

data class PedestrianState(
    val route: PedestrianRoute,
    var progress: Float = 0f,
    var direction: Float = 1f,
    var x: Float = route.startX,
    var z: Float = route.startZ,
    var yawDeg: Float = 0f
)

data class MissionProgress(
    val mission: MissionSpec,
    val checkpointIndex: Int = 0,
    val elapsedSec: Float = 0f,
    val remainingSec: Float = mission.timeLimitSec,
    val distanceToTargetMeters: Float = 0f,
    val targetAngleRelativeDeg: Float = 0f,
    val completed: Boolean = false,
    val failed: Boolean = false,
    val failureReason: String = "",
    val recentEventBanner: String? = null
)

class DrivingSimulation(
    private var vehicleSpec: VehicleSpec,
    private var engineLevel: Int,
    private var nitroLevel: Int,
    private var mission: MissionSpec
) {
    var player = PlayerTelemetry(
        x = mission.spawnX,
        z = mission.spawnZ,
        yawDeg = mission.spawnYawDeg
    )
        private set

    var missionState = createInitialMissionState(mission)
        private set

    val aiCars: List<AiCarState> = listOf(
        AiCarState(
            id = "traffic_angkot_1",
            assetPath = "models/angkot-minivan.glb",
            scale = VehicleCatalog.ANGKOT_MINIVAN.modelScale,
            offsetY = VehicleCatalog.ANGKOT_MINIVAN.modelOffsetY,
            waypoints = CityWorldLayout.outerLoopWaypoints,
            waypointIdx = 0,
            x = -41.8f,
            z = -20f,
            yawDeg = 90f,
            targetSpeedMs = 11.5f
        ),
        AiCarState(
            id = "traffic_suv_1",
            assetPath = "models/black-suv.glb",
            scale = VehicleCatalog.BLACK_SUV.modelScale,
            offsetY = VehicleCatalog.BLACK_SUV.modelOffsetY,
            waypoints = CityWorldLayout.innerLoopWaypoints,
            waypointIdx = 2,
            x = 41.8f,
            z = -15f,
            yawDeg = 0f,
            targetSpeedMs = 13.0f
        ),
        AiCarState(
            id = "rival_supercar",
            assetPath = "models/mid-engine-supercar.glb",
            scale = VehicleCatalog.SUPER_CAR.modelScale,
            offsetY = VehicleCatalog.SUPER_CAR.modelOffsetY,
            waypoints = CityWorldLayout.innerLoopWaypoints,
            waypointIdx = 0,
            x = -38f,
            z = 2.2f,
            yawDeg = 90f,
            targetSpeedMs = 18.5f
        )
    )

    val pedestrians: List<PedestrianState> = CityWorldLayout.pedestrianRoutes.map { route ->
        PedestrianState(route = route)
    }

    private var eventBannerTimer = 0f
    private var driftPointsFloat = 0f
    private var freeRoamRewardBucket = 0f

    fun reset(
        newVehicle: VehicleSpec = vehicleSpec,
        newEngineLevel: Int = engineLevel,
        newNitroLevel: Int = nitroLevel,
        newMission: MissionSpec = mission
    ) {
        vehicleSpec = newVehicle
        engineLevel = newEngineLevel
        nitroLevel = newNitroLevel
        mission = newMission
        player = PlayerTelemetry(
            x = newMission.spawnX,
            z = newMission.spawnZ,
            yawDeg = newMission.spawnYawDeg
        )
        missionState = createInitialMissionState(newMission)
        driftPointsFloat = 0f
        eventBannerTimer = 0f
        resetAiCarsForMission(newMission)
    }

    private fun resetAiCarsForMission(m: MissionSpec) {
        aiCars.getOrNull(2)?.let { rival ->
            if (m.hasRivals) {
                rival.x = m.spawnX + 3.2f
                rival.z = m.spawnZ + 3.0f
                rival.waypointIdx = 0
            } else {
                rival.x = 0f
                rival.z = -41.8f
            }
        }
    }

    private fun createInitialMissionState(m: MissionSpec): MissionProgress {
        val cp = m.checkpoints.firstOrNull()
        val dist = if (cp != null) hypot(cp.x - m.spawnX, cp.z - m.spawnZ) else 0f
        return MissionProgress(
            mission = m,
            checkpointIndex = 0,
            elapsedSec = 0f,
            remainingSec = m.timeLimitSec,
            distanceToTargetMeters = dist
        )
    }

    fun step(dtRaw: Float, inputs: DrivingInputs): Int {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        var freeRoamCashAwarded = 0

        if (missionState.completed || missionState.failed) {
            updateAiVehicles(dt)
            updatePedestrians(dt)
            return 0
        }

        // Upgrade multipliers
        val engineMult = 1f + (engineLevel - 1) * 0.08f
        val nitroMult = 1f + (nitroLevel - 1) * 0.07f

        val maxSpeedMs = (vehicleSpec.maxSpeedKmh / 3.6f) * engineMult
        val accelForce = vehicleSpec.acceleration * engineMult

        val yawRad = Math.toRadians(player.yawDeg.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)

        var vx = player.vx
        var vz = player.vz
        var forwardSpeed = vx * fwdX + vz * fwdZ
        var lateralSpeed = vx * rightX + vz * rightZ

        // Nitro & Fuel
        var nitroPct = player.nitroPct
        var fuelPct = player.fuelPct
        val hasFuel = fuelPct > 0.5f
        val nitroActive = inputs.nitro && nitroPct > 2f && inputs.throttle > 0.1f && hasFuel
        val boost = if (nitroActive) vehicleSpec.nitroPower * nitroMult else 1.0f

        if (nitroActive) {
            nitroPct = (nitroPct - 24f * dt).coerceAtLeast(0f)
        } else {
            nitroPct = (nitroPct + 5.5f * dt).coerceAtMost(100f)
        }

        // Throttle & Braking / Reverse
        val driveForce = if (hasFuel) inputs.throttle * accelForce * boost else inputs.throttle * 4.5f
        forwardSpeed += driveForce * dt

        if (inputs.brake > 0.05f) {
            if (forwardSpeed > 1.2f) {
                forwardSpeed = max(0f, forwardSpeed - inputs.brake * 34f * dt)
            } else {
                forwardSpeed = max(-14f, forwardSpeed - inputs.brake * 16f * dt)
            }
        }

        // Aerodynamic drag & rolling resistance
        val drag = if (inputs.throttle < 0.05f && inputs.brake < 0.05f) 1.45f else 0.42f
        forwardSpeed *= max(0f, 1f - drag * dt)
        val cappedMax = maxSpeedMs * (if (nitroActive) 1.22f else 1f)
        forwardSpeed = forwardSpeed.coerceIn(-15f, cappedMax)

        // Steering
        val speedFactor = (abs(forwardSpeed) / 9f).coerceIn(0f, 1f)
        val reverseFlip = if (forwardSpeed < -0.5f) -1f else 1f
        val driftTurnBoost = if (inputs.handbrake) 1.35f else 1.0f
        val yawDelta = inputs.steer * vehicleSpec.handling * 52f * speedFactor * reverseFlip * driftTurnBoost * dt
        val newYawDeg = ((player.yawDeg - yawDelta) % 360f + 360f) % 360f

        val newYawRad = Math.toRadians(newYawDeg.toDouble()).toFloat()
        val nFwdX = sin(newYawRad)
        val nFwdZ = cos(newYawRad)
        val nRightX = cos(newYawRad)
        val nRightZ = -sin(newYawRad)

        // Lateral grip (lower grip during handbrake creates smooth drift!)
        val grip = if (inputs.handbrake) 2.1f else (8.5f * vehicleSpec.driftGrip)
        lateralSpeed *= max(0f, 1f - grip * dt)

        vx = nFwdX * forwardSpeed + nRightX * lateralSpeed
        vz = nFwdZ * forwardSpeed + nRightZ * lateralSpeed

        var nextX = player.x + vx * dt
        var nextZ = player.z + vz * dt

        // World Boundary clamp
        val limit = CityWorldLayout.WORLD_LIMIT
        if (nextX < -limit) {
            nextX = -limit; vx = abs(vx) * 0.35f
        } else if (nextX > limit) {
            nextX = limit; vx = -abs(vx) * 0.35f
        }
        if (nextZ < -limit) {
            nextZ = -limit; vz = abs(vz) * 0.35f
        } else if (nextZ > limit) {
            nextZ = limit; vz = -abs(vz) * 0.35f
        }

        // Solid Building / Prop AABB Collision Resolution
        val carRadius = 1.45f
        for (prop in CityWorldLayout.allSolidColliders) {
            if (prop.colliderHalfWidth <= 0f) continue
            val dx = nextX - prop.x
            val dz = nextZ - prop.z
            val overlapX = (prop.colliderHalfWidth + carRadius) - abs(dx)
            val overlapZ = (prop.colliderHalfDepth + carRadius) - abs(dz)
            if (overlapX > 0f && overlapZ > 0f) {
                if (overlapX < overlapZ) {
                    nextX += if (dx >= 0f) overlapX else -overlapX
                    vx *= -0.25f
                } else {
                    nextZ += if (dz >= 0f) overlapZ else -overlapZ
                    vz *= -0.25f
                }
            }
        }

        val stepDist = hypot(nextX - player.x, nextZ - player.z)
        val speedMs = hypot(vx, vz)
        val speedKmh = speedMs * 3.6f

        // Fuel consumption & Petrol Station refuel
        val atPetrol = CityWorldLayout.fuelZones.any { zone ->
            hypot(nextX - zone.x, nextZ - zone.z) <= zone.radius
        }
        if (atPetrol) {
            fuelPct = min(100f, fuelPct + 38f * dt)
            nitroPct = min(100f, nitroPct + 42f * dt)
        } else {
            val consumption = (0.28f + (speedMs / 35f) * 0.55f) * dt
            fuelPct = max(0f, fuelPct - consumption)
        }

        // Drift detection & scoring
        val slipAngle = abs(lateralSpeed)
        val isDrifting = speedMs > 7f && (slipAngle > 2.8f || (inputs.handbrake && abs(inputs.steer) > 0.2f))
        var currentDriftPts = player.currentDriftPoints
        var totalDriftScore = player.totalDriftScore
        if (isDrifting) {
            driftPointsFloat += (slipAngle * 18f + speedKmh * 0.55f) * dt
            currentDriftPts = driftPointsFloat.toInt()
            nitroPct = min(100f, nitroPct + 11f * dt)
        } else if (currentDriftPts > 0) {
            totalDriftScore += currentDriftPts
            if (mission.type == MissionType.FREE_ROAM && currentDriftPts >= 100) {
                freeRoamRewardBucket += currentDriftPts / 12f
                if (freeRoamRewardBucket >= 25f) {
                    freeRoamCashAwarded = freeRoamRewardBucket.toInt()
                    freeRoamRewardBucket = 0f
                }
            }
            driftPointsFloat = 0f
            currentDriftPts = 0
        }

        // Gear & RPM telemetry
        val gear: String
        val rpm: Float
        if (forwardSpeed < -0.5f) {
            gear = "R"
            rpm = (0.25f + abs(forwardSpeed) / 16f).coerceIn(0.2f, 0.95f)
        } else if (speedKmh < 2f && inputs.throttle < 0.1f) {
            gear = "N"
            rpm = 0.14f
        } else {
            val gearIdx = ((speedKmh / (vehicleSpec.maxSpeedKmh * engineMult)) * 5.9f).toInt().coerceIn(0, 5) + 1
            gear = gearIdx.toString()
            val ratio = (speedKmh / (vehicleSpec.maxSpeedKmh * engineMult)).coerceIn(0f, 1f)
            rpm = (0.22f + ((ratio * 6f) % 1f) * 0.72f).coerceIn(0.2f, 0.99f)
        }

        val wheelSpinDelta = (forwardSpeed / 0.34f) * dt
        val targetSteerVisual = -inputs.steer * 28f
        val steerVisual = player.steerVisualDeg + (targetSteerVisual - player.steerVisualDeg) * min(1f, 12f * dt)
        val bodyRoll = (-inputs.steer * (speedMs / 25f) * 3.5f).coerceIn(-4.5f, 4.5f)

        player = player.copy(
            x = nextX,
            z = nextZ,
            vx = vx,
            vz = vz,
            yawDeg = newYawDeg,
            speedKmh = speedKmh,
            speedMs = speedMs,
            rpmNormalized = rpm,
            gear = gear,
            nitroPct = nitroPct,
            fuelPct = fuelPct,
            isDrifting = isDrifting,
            isNitroActive = nitroActive,
            isAtPetrolStation = atPetrol,
            currentDriftPoints = currentDriftPts,
            totalDriftScore = totalDriftScore,
            distanceMeters = player.distanceMeters + stepDist,
            wheelSpinRad = (player.wheelSpinRad + wheelSpinDelta) % (2f * PI.toFloat()),
            steerVisualDeg = steerVisual,
            bodyRollDeg = bodyRoll
        )

        updateAiVehicles(dt)
        updatePedestrians(dt)
        updateMissionProgress(dt)

        return freeRoamCashAwarded
    }

    private fun updateAiVehicles(dt: Float) {
        for (car in aiCars) {
            val target = car.waypoints[car.waypointIdx]
            val dx = target.x - car.x
            val dz = target.z - car.z
            val dist = hypot(dx, dz)
            if (dist < 4.5f) {
                car.waypointIdx = (car.waypointIdx + 1) % car.waypoints.size
            } else {
                val targetYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                val diff = normalizeAngleDeg(targetYaw - car.yawDeg)
                car.yawDeg = (car.yawDeg + diff * min(1f, 4.5f * dt) + 360f) % 360f
                val rad = Math.toRadians(car.yawDeg.toDouble()).toFloat()
                car.x += sin(rad) * car.targetSpeedMs * dt
                car.z += cos(rad) * car.targetSpeedMs * dt
            }
        }
    }

    private fun updatePedestrians(dt: Float) {
        for (ped in pedestrians) {
            val r = ped.route
            val totalLen = hypot(r.endX - r.startX, r.endZ - r.startZ).coerceAtLeast(1f)
            ped.progress += (r.speed / totalLen) * ped.direction * dt
            if (ped.progress >= 1f) {
                ped.progress = 1f
                ped.direction = -1f
            } else if (ped.progress <= 0f) {
                ped.progress = 0f
                ped.direction = 1f
            }
            ped.x = r.startX + (r.endX - r.startX) * ped.progress
            ped.z = r.startZ + (r.endZ - r.startZ) * ped.progress
            val dx = (r.endX - r.startX) * ped.direction
            val dz = (r.endZ - r.startZ) * ped.direction
            ped.yawDeg = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        }
    }

    private fun updateMissionProgress(dt: Float) {
        if (eventBannerTimer > 0f) {
            eventBannerTimer -= dt
            if (eventBannerTimer <= 0f) {
                missionState = missionState.copy(recentEventBanner = null)
            }
        }

        if (mission.type == MissionType.FREE_ROAM) return

        val newElapsed = missionState.elapsedSec + dt
        val newRemaining = max(0f, mission.timeLimitSec - newElapsed)

        if (newRemaining <= 0f) {
            missionState = missionState.copy(
                elapsedSec = newElapsed,
                remainingSec = 0f,
                failed = true,
                failureReason = "Time Expired"
            )
            return
        }

        val cpList = mission.checkpoints
        val idx = missionState.checkpointIndex
        if (idx < cpList.size) {
            val cp = cpList[idx]
            val dist = hypot(cp.x - player.x, cp.z - player.z)
            val targetBearing = Math.toDegrees(atan2((cp.x - player.x).toDouble(), (cp.z - player.z).toDouble())).toFloat()
            val relAngle = normalizeAngleDeg(targetBearing - player.yawDeg)

            if (dist <= cp.radius) {
                val nextIdx = idx + 1
                if (nextIdx >= cpList.size) {
                    val effectiveScore = player.totalDriftScore + player.currentDriftPoints
                    if (mission.type == MissionType.DRIFT_SPEED && effectiveScore < mission.targetScore) {
                        missionState = missionState.copy(
                            elapsedSec = newElapsed,
                            remainingSec = newRemaining,
                            distanceToTargetMeters = dist,
                            targetAngleRelativeDeg = relAngle,
                            recentEventBanner = "Need ${mission.targetScore - effectiveScore} more Drift Pts!"
                        )
                        eventBannerTimer = 2.0f
                    } else {
                        missionState = missionState.copy(
                            checkpointIndex = nextIdx,
                            elapsedSec = newElapsed,
                            remainingSec = newRemaining,
                            distanceToTargetMeters = 0f,
                            completed = true,
                            recentEventBanner = "FINISH!"
                        )
                    }
                } else {
                    val nextCp = cpList[nextIdx]
                    val nextDist = hypot(nextCp.x - player.x, nextCp.z - player.z)
                    eventBannerTimer = 2.2f
                    missionState = missionState.copy(
                        checkpointIndex = nextIdx,
                        elapsedSec = newElapsed,
                        remainingSec = newRemaining,
                        distanceToTargetMeters = nextDist,
                        recentEventBanner = "${cp.label} Cleared! +2.0s Nitro"
                    )
                    player = player.copy(nitroPct = min(100f, player.nitroPct + 20f))
                }
            } else {
                missionState = missionState.copy(
                    elapsedSec = newElapsed,
                    remainingSec = newRemaining,
                    distanceToTargetMeters = dist,
                    targetAngleRelativeDeg = relAngle
                )
            }
        }
    }

    private fun normalizeAngleDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }
}
