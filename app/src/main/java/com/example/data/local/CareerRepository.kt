package com.example.data.local

import com.example.game.missions.MedalTier
import com.example.game.missions.MissionCatalog
import com.example.game.missions.MissionSpec
import com.example.game.vehicle.VehicleCatalog
import com.example.game.vehicle.VehicleSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CareerState(
    val credits: Int = 1500,
    val selectedVehicle: VehicleSpec = VehicleCatalog.APEX_GT_R8,
    val unlockedVehicleIds: Set<String> = setOf(VehicleCatalog.APEX_GT_R8.id),
    val vehicleUpgrades: Map<String, VehicleUnlockEntity> = emptyMap(),
    val missionRecords: Map<String, MissionRecordEntity> = emptyMap(),
    val totalDistanceKm: Float = 0f,
    val totalDriftScore: Int = 0,
    val missionsCompleted: Int = 0
)

data class MissionResultSummary(
    val mission: MissionSpec,
    val success: Boolean,
    val elapsedTimeSec: Float,
    val medal: MedalTier,
    val creditsEarned: Int,
    val driftScore: Int,
    val isNewRecord: Boolean,
    val rewardAlreadyClaimedNote: Boolean
)

enum class UpgradeStat {
    ENGINE,
    NITRO,
    HANDLING,
    BRAKING
}

class CareerRepository(private val dao: PdgDao) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    init {
        scope.launch {
            writeMutex.withLock { ensureSeededUnlocked() }
        }
    }

    suspend fun ensureSeeded() = writeMutex.withLock {
        ensureSeededUnlocked()
    }

    private suspend fun ensureSeededUnlocked() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(CareerProfileEntity())
        }
        VehicleCatalog.all.forEach { spec ->
            if (dao.getVehicleOnce(spec.id) == null) {
                dao.upsertVehicle(
                    VehicleUnlockEntity(
                        vehicleId = spec.id,
                        unlocked = spec.price == 0,
                        paintColorId = spec.defaultPaintColorId,
                        paintFinishId = spec.defaultPaintFinishId
                    )
                )
            }
        }
    }

    val careerStateFlow: Flow<CareerState> = combine(
        dao.observeProfile(),
        dao.observeVehicles(),
        dao.observeMissionRecords()
    ) { profile, vehicles, records ->
        val p = profile ?: CareerProfileEntity()
        val unlockedIds = vehicles.filter { it.unlocked }.map { it.vehicleId }.toSet() + VehicleCatalog.APEX_GT_R8.id
        CareerState(
            credits = p.credits,
            selectedVehicle = VehicleCatalog.byId(p.selectedVehicleId),
            unlockedVehicleIds = unlockedIds,
            vehicleUpgrades = vehicles.associateBy { it.vehicleId },
            missionRecords = records.associateBy { it.missionId },
            totalDistanceKm = p.totalDistanceMeters / 1000f,
            totalDriftScore = p.totalDriftScore,
            missionsCompleted = p.missionsCompleted
        )
    }

    suspend fun selectVehicle(vehicleId: String) = writeMutex.withLock {
        ensureSeededUnlocked()
        val v = dao.getVehicleOnce(vehicleId)
        if (v?.unlocked == true || vehicleId == VehicleCatalog.APEX_GT_R8.id) {
            val p = dao.getProfileOnce() ?: CareerProfileEntity()
            dao.upsertProfile(p.copy(selectedVehicleId = vehicleId))
        }
    }

    suspend fun setVehicleAppearance(
        vehicleId: String,
        paintColorId: String,
        paintFinishId: String
    ) = writeMutex.withLock {
        ensureSeededUnlocked()
        val spec = VehicleCatalog.byId(vehicleId)
        val existing = dao.getVehicleOnce(vehicleId) ?: VehicleUnlockEntity(
            vehicleId = spec.id,
            unlocked = spec.price == 0,
            paintColorId = spec.defaultPaintColorId,
            paintFinishId = spec.defaultPaintFinishId
        )
        dao.upsertVehicle(
            existing.copy(
                paintColorId = paintColorId,
                paintFinishId = paintFinishId
            )
        )
    }

    suspend fun unlockVehicle(spec: VehicleSpec): Boolean = writeMutex.withLock {
        ensureSeededUnlocked()
        val p = dao.getProfileOnce() ?: CareerProfileEntity()
        val existing = dao.getVehicleOnce(spec.id)
        if (existing?.unlocked == true) {
            dao.upsertProfile(p.copy(selectedVehicleId = spec.id))
            return@withLock true
        }
        if (p.credits < spec.price) return@withLock false
        dao.upsertProfile(p.copy(credits = p.credits - spec.price, selectedVehicleId = spec.id))
        dao.upsertVehicle(
            (existing ?: VehicleUnlockEntity(
                vehicleId = spec.id,
                unlocked = true,
                paintColorId = spec.defaultPaintColorId,
                paintFinishId = spec.defaultPaintFinishId
            )).copy(unlocked = true)
        )
        true
    }

    suspend fun upgradeStat(vehicleId: String, stat: UpgradeStat): Boolean = writeMutex.withLock {
        ensureSeededUnlocked()
        val p = dao.getProfileOnce() ?: return@withLock false
        val v = dao.getVehicleOnce(vehicleId) ?: return@withLock false
        if (!v.unlocked) return@withLock false

        val currentLv = when (stat) {
            UpgradeStat.ENGINE -> v.engineLevel
            UpgradeStat.NITRO -> v.nitroLevel
            UpgradeStat.HANDLING -> v.handlingLevel
            UpgradeStat.BRAKING -> v.brakingLevel
        }
        if (currentLv >= 5) return@withLock false
        val cost = currentLv * 450
        if (p.credits < cost) return@withLock false

        val updated = when (stat) {
            UpgradeStat.ENGINE -> v.copy(engineLevel = currentLv + 1)
            UpgradeStat.NITRO -> v.copy(nitroLevel = currentLv + 1)
            UpgradeStat.HANDLING -> v.copy(handlingLevel = currentLv + 1)
            UpgradeStat.BRAKING -> v.copy(brakingLevel = currentLv + 1)
        }
        dao.upsertProfile(p.copy(credits = p.credits - cost))
        dao.upsertVehicle(updated)
        true
    }

    suspend fun recordFreeRoamProgress(distanceMeters: Float, driftPoints: Int, bonusCredits: Int) = writeMutex.withLock {
        ensureSeededUnlocked()
        val p = dao.getProfileOnce() ?: CareerProfileEntity()
        dao.upsertProfile(
            p.copy(
                credits = p.credits + bonusCredits,
                totalDistanceMeters = p.totalDistanceMeters + distanceMeters,
                totalDriftScore = p.totalDriftScore + driftPoints
            )
        )
    }

    suspend fun recordMissionComplete(
        mission: MissionSpec,
        elapsedTimeSec: Float,
        driftScore: Int,
        distanceMeters: Float
    ): MissionResultSummary = writeMutex.withLock {
        ensureSeededUnlocked()
        val p = dao.getProfileOnce() ?: CareerProfileEntity()
        val medal = when {
            elapsedTimeSec <= mission.goldTimeSec -> MedalTier.GOLD
            elapsedTimeSec <= mission.silverTimeSec -> MedalTier.SILVER
            else -> MedalTier.BRONZE
        }

        val existing = dao.getMissionRecordOnce(mission.id)
        val prevClaimedRank = existing?.rewardClaimedRank ?: 0

        // Prevent duplicate reward farming: base mission reward paid once; upgrading medal unlocks tier bonus!
        val tierTotal = { rank: Int ->
            when (rank) {
                3 -> (mission.rewardCredits * 1.5f).toInt()
                2 -> (mission.rewardCredits * 1.25f).toInt()
                1 -> mission.rewardCredits
                else -> 0
            }
        }
        val newlyEarnedTier = (tierTotal(medal.rank) - tierTotal(prevClaimedRank)).coerceAtLeast(0)
        val driftBonus = if (newlyEarnedTier > 0) (driftScore / 15) else 0
        val totalEarned = newlyEarnedTier + driftBonus
        val alreadyClaimed = newlyEarnedTier == 0

        val isNewBestTime = existing?.bestTimeSec == null || elapsedTimeSec < existing.bestTimeSec
        val updatedBestTime = if (isNewBestTime) elapsedTimeSec else existing?.bestTimeSec
        val updatedMedal = maxOf(existing?.bestMedalRank ?: 0, medal.rank)
        val updatedClaimedRank = maxOf(prevClaimedRank, medal.rank)
        val updatedBestScore = maxOf(existing?.bestScore ?: 0, driftScore)

        dao.upsertMissionRecord(
            MissionRecordEntity(
                missionId = mission.id,
                bestTimeSec = updatedBestTime,
                bestScore = updatedBestScore,
                bestMedalRank = updatedMedal,
                rewardClaimedRank = updatedClaimedRank
            )
        )
        dao.upsertProfile(
            p.copy(
                credits = p.credits + totalEarned,
                totalDistanceMeters = p.totalDistanceMeters + distanceMeters,
                totalDriftScore = p.totalDriftScore + driftScore,
                missionsCompleted = p.missionsCompleted + (if (prevClaimedRank == 0) 1 else 0)
            )
        )
        MissionResultSummary(
            mission = mission,
            success = true,
            elapsedTimeSec = elapsedTimeSec,
            medal = medal,
            creditsEarned = totalEarned,
            driftScore = driftScore,
            isNewRecord = isNewBestTime,
            rewardAlreadyClaimedNote = alreadyClaimed
        )
    }

    fun getNextMission(currentMissionId: String): MissionSpec? {
        val list = MissionCatalog.missions
        val idx = list.indexOfFirst { it.id == currentMissionId }
        return if (idx in 0 until list.lastIndex) list[idx + 1] else null
    }
}
