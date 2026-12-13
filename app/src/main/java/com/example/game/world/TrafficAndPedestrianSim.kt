package com.example.game.world

import com.example.game.physics.TrafficCollider
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class TrafficSignalPhase {
    GREEN_NS,
    YELLOW,
    GREEN_EW
}

data class TrafficAgentState(
    val id: String,
    val assetPath: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val scale: Float,
    val route: List<TrafficRouteNode>,
    var targetNodeIdx: Int,
    var speedMs: Float,
    val maxSpeedMs: Float,
    val isRacer: Boolean = false
)

data class PedestrianAgentState(
    val id: String,
    val route: PedestrianRoute,
    var x: Float,
    var z: Float,
    var yawDeg: Float,
    var goingToEnd: Boolean = true,
    var animTimeSec: Float = 0f
)

/**
 * Simulates Tanzanian left-hand traffic loops, traffic-light phase pauses, and sidewalk pedestrians.
 */
class TrafficAndPedestrianSim {
    val trafficAgents = mutableListOf<TrafficAgentState>()
    val pedestrianAgents = mutableListOf<PedestrianAgentState>()

    var signalPhase: TrafficSignalPhase = TrafficSignalPhase.GREEN_NS
        private set
    private var signalTimerSec = 0f

    fun reset(includeRivalRacers: Boolean) {
        trafficAgents.clear()
        pedestrianAgents.clear()
        signalTimerSec = 0f
        signalPhase = TrafficSignalPhase.GREEN_NS

        val outer = CityWorldLayout.leftHandOuterLoop
        val inner = CityWorldLayout.leftHandInnerLoop

        trafficAgents.add(
            TrafficAgentState(
                id = "ai_angkot_1",
                assetPath = "game/models/10_PUBLIC_TRANSPORT/angkot-minivan.glb",
                x = outer[0].x, y = 0.98f, z = outer[0].z,
                yawDeg = 270f, scale = 2.1f, route = outer, targetNodeIdx = 1,
                speedMs = 8.5f, maxSpeedMs = 10.5f
            )
        )
        trafficAgents.add(
            TrafficAgentState(
                id = "ai_suv_1",
                assetPath = "game/models/11_SECOND_VEHICLE/black-suv.glb",
                x = outer[2].x, y = 0.98f, z = outer[2].z,
                yawDeg = 90f, scale = 2.3f, route = outer, targetNodeIdx = 3,
                speedMs = 9.5f, maxSpeedMs = 12.0f
            )
        )
        trafficAgents.add(
            TrafficAgentState(
                id = "ai_angkot_2",
                assetPath = "game/models/10_PUBLIC_TRANSPORT/angkot-minivan.glb",
                x = inner[1].x, y = 0.98f, z = inner[1].z,
                yawDeg = 90f, scale = 2.1f, route = inner, targetNodeIdx = 2,
                speedMs = 8.0f, maxSpeedMs = 10.0f
            )
        )

        if (includeRivalRacers) {
            trafficAgents.add(
                TrafficAgentState(
                    id = "rival_supercar",
                    assetPath = "game/models/01_CARS/mid-engine-supercar.glb",
                    x = -24f, y = 0f, z = 2.2f,
                    yawDeg = 90f, scale = 1.0f, route = inner, targetNodeIdx = 4,
                    speedMs = 15f, maxSpeedMs = 21f, isRacer = true
                )
            )
        }

        CityWorldLayout.pedestrianRoutes.forEachIndexed { idx, r ->
            pedestrianAgents.add(
                PedestrianAgentState(
                    id = "ped_$idx",
                    route = r,
                    x = r.startX,
                    z = r.startZ,
                    yawDeg = r.yawOffsetDeg,
                    goingToEnd = true,
                    animTimeSec = idx * 0.45f
                )
            )
        }
    }

    fun step(dtRaw: Float, playerX: Float, playerZ: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        signalTimerSec = (signalTimerSec + dt) % 14.0f
        signalPhase = when {
            signalTimerSec < 6.0f -> TrafficSignalPhase.GREEN_NS
            signalTimerSec < 7.0f -> TrafficSignalPhase.YELLOW
            signalTimerSec < 13.0f -> TrafficSignalPhase.GREEN_EW
            else -> TrafficSignalPhase.YELLOW
        }

        for (i in trafficAgents.indices) {
            val agent = trafficAgents[i]
            val target = agent.route[agent.targetNodeIdx]
            val dx = target.x - agent.x
            val dz = target.z - agent.z
            val dist = hypot(dx, dz)

            if (dist < 2.5f) {
                agent.targetNodeIdx = (agent.targetNodeIdx + 1) % agent.route.size
            }

            val desiredYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            val dirX = if (dist > 0.01f) dx / dist else sin(Math.toRadians(desiredYaw.toDouble())).toFloat()
            val dirZ = if (dist > 0.01f) dz / dist else cos(Math.toRadians(desiredYaw.toDouble())).toFloat()

            var desiredSpeed = agent.maxSpeedMs

            // Slow/stop if player or another traffic car is directly ahead within 10m
            val pDx = playerX - agent.x
            val pDz = playerZ - agent.z
            val pDist = hypot(pDx, pDz)
            if (pDist < 10.5f && (pDx * dirX + pDz * dirZ) > 0.45f * pDist) {
                desiredSpeed = if (pDist < 5.5f) 0f else agent.maxSpeedMs * 0.35f
            }

            for (j in trafficAgents.indices) {
                if (i == j) continue
                val other = trafficAgents[j]
                val oDx = other.x - agent.x
                val oDz = other.z - agent.z
                val oDist = hypot(oDx, oDz)
                if (oDist < 9.5f && (oDx * dirX + oDz * dirZ) > 0.5f * oDist) {
                    desiredSpeed = 0f
                    break
                }
            }

            // Traffic signal yield near central intersection if non-racer
            if (!agent.isRacer) {
                val distToOrigin = hypot(agent.x, agent.z)
                if (distToOrigin in 6.5f..11.5f) {
                    val movingNS = kotlin.math.abs(dirZ) > kotlin.math.abs(dirX)
                    val blocked = (movingNS && signalPhase == TrafficSignalPhase.GREEN_EW) ||
                        (!movingNS && signalPhase == TrafficSignalPhase.GREEN_NS) ||
                        signalPhase == TrafficSignalPhase.YELLOW
                    if (blocked) {
                        desiredSpeed = 0f
                    }
                }
            }

            val accelRate = if (desiredSpeed > agent.speedMs) 7.5f else 13.0f
            agent.speedMs += (desiredSpeed - agent.speedMs) * (accelRate * dt).coerceIn(0f, 1f)

            val nx = (agent.x + dirX * agent.speedMs * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)
            val nz = (agent.z + dirZ * agent.speedMs * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)

            trafficAgents[i] = agent.copy(
                x = nx,
                z = nz,
                yawDeg = desiredYaw,
                targetNodeIdx = agent.targetNodeIdx,
                speedMs = agent.speedMs
            )
        }

        for (ped in pedestrianAgents) {
            val destX = if (ped.goingToEnd) ped.route.endX else ped.route.startX
            val destZ = if (ped.goingToEnd) ped.route.endZ else ped.route.startZ
            val dx = destX - ped.x
            val dz = destZ - ped.z
            val dist = hypot(dx, dz)
            if (dist < 0.45f) {
                ped.goingToEnd = !ped.goingToEnd
            } else {
                val vx = (dx / dist) * ped.route.speed
                val vz = (dz / dist) * ped.route.speed
                ped.x = (ped.x + vx * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)
                ped.z = (ped.z + vz * dt).coerceIn(-CityWorldLayout.WORLD_LIMIT, CityWorldLayout.WORLD_LIMIT)
                ped.yawDeg = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            }
            ped.animTimeSec += dt
        }
    }

    fun colliders(): List<TrafficCollider> =
        trafficAgents.map { TrafficCollider(it.x, it.z, radius = 1.95f) }
}
