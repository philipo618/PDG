package com.example.game.missions

import kotlin.math.atan2
import kotlin.math.hypot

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

class MissionManager {
    var state: MissionProgress = MissionProgress(MissionCatalog.FREE_ROAM)
        private set

    private var eventBannerTimer = 0f

    fun startMission(mission: MissionSpec) {
        val cp = mission.checkpoints.firstOrNull()
        val dist = if (cp != null) hypot(cp.x - mission.spawnX, cp.z - mission.spawnZ) else 0f
        eventBannerTimer = 0f
        state = MissionProgress(
            mission = mission,
            checkpointIndex = 0,
            elapsedSec = 0f,
            remainingSec = mission.timeLimitSec,
            distanceToTargetMeters = dist
        )
    }

    /**
     * Returns nitro bonus (0..25f) when a checkpoint is cleared.
     */
    fun update(
        dt: Float,
        playerX: Float,
        playerZ: Float,
        playerYawDeg: Float,
        effectiveDriftScore: Int
    ): Float {
        if (eventBannerTimer > 0f) {
            eventBannerTimer -= dt
            if (eventBannerTimer <= 0f) {
                state = state.copy(recentEventBanner = null)
            }
        }

        val m = state.mission
        if (m.type == MissionType.FREE_ROAM || state.completed || state.failed) return 0f

        val nextElapsed = state.elapsedSec + dt
        val nextRemaining = (m.timeLimitSec - nextElapsed).coerceAtLeast(0f)
        if (nextRemaining <= 0f) {
            state = state.copy(
                elapsedSec = nextElapsed,
                remainingSec = 0f,
                failed = true,
                failureReason = "Time Expired"
            )
            return 0f
        }

        val cpList = m.checkpoints
        val idx = state.checkpointIndex
        if (idx >= cpList.size) return 0f

        val cp = cpList[idx]
        val dist = hypot(cp.x - playerX, cp.z - playerZ)
        val bearing = Math.toDegrees(atan2((cp.x - playerX).toDouble(), (cp.z - playerZ).toDouble())).toFloat()
        val relAngle = normalizeAngleDeg(bearing - playerYawDeg)

        if (dist <= cp.radius) {
            val nextIdx = idx + 1
            if (nextIdx >= cpList.size) {
                if (m.type == MissionType.DRIFT_SPEED && effectiveDriftScore < m.targetScore) {
                    eventBannerTimer = 2.0f
                    state = state.copy(
                        elapsedSec = nextElapsed,
                        remainingSec = nextRemaining,
                        distanceToTargetMeters = dist,
                        targetAngleRelativeDeg = relAngle,
                        recentEventBanner = "Need ${m.targetScore - effectiveDriftScore} more Drift Pts!"
                    )
                    return 0f
                }
                state = state.copy(
                    checkpointIndex = nextIdx,
                    elapsedSec = nextElapsed,
                    remainingSec = nextRemaining,
                    distanceToTargetMeters = 0f,
                    completed = true,
                    recentEventBanner = "FINISH!"
                )
                return 0f
            } else {
                val nextCp = cpList[nextIdx]
                val nextDist = hypot(nextCp.x - playerX, nextCp.z - playerZ)
                eventBannerTimer = 2.2f
                state = state.copy(
                    checkpointIndex = nextIdx,
                    elapsedSec = nextElapsed,
                    remainingSec = nextRemaining,
                    distanceToTargetMeters = nextDist,
                    recentEventBanner = "${cp.label} Cleared! +20% Nitro"
                )
                return 20f
            }
        } else {
            state = state.copy(
                elapsedSec = nextElapsed,
                remainingSec = nextRemaining,
                distanceToTargetMeters = dist,
                targetAngleRelativeDeg = relAngle
            )
        }
        return 0f
    }

    private fun normalizeAngleDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }
}
