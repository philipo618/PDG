package com.example.data.local

import com.example.data.model.MedalTier
import com.example.data.model.MissionCatalog
import com.example.data.model.MissionSpec
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class CareerState(
    val credits: Int = 1500,
    val selectedVehicle: VehicleSpec = VehicleCatalog.SUPER_CAR,
    val unlockedVehicleIds: Set<String> = setOf(VehicleCatalog.SUPER_CAR.id),
    val vehicleUpgrades: Map<String, VehicleUnlockEntity> = emptyMap(),
    val missionRecords: Map<String, MissionRecordEntity> = emptyMap(),
    val totalDistanceKm: Float = 0f,
    val totalDriftScore: Int = 0,
    val missionsCompleted: Int = 0
)

class CareerRepository(private val dao: PdgDao) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch { ensureSeeded() }
    }

    private suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(CareerProfileEntity())
        }
        VehicleCatalog.all.forEach { spec ->
            if (dao.getVehicleOnce(spec.id) == null) {
                dao.upsertVehicle(
                    VehicleUnlockEntity(
                        vehicleId = spec.id,
                        unlocked = spec.price == 0,
                        engineLevel = 1,
                        nitroLevel = 1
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
        val unlockedIds = vehicles.filter { it.unlocked }.map { it.vehicleId }.toSet() + VehicleCatalog.SUPER_CAR.id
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

    suspend fun selectVehicle(vehicleId: String) {
        ensureSeeded()
        val v = dao.getVehicleOnce(vehicleId)
        if (v?.unlocked == true || vehicleId == VehicleCatalog.SUPER_CAR.id) {
            val p = dao.getProfileOnce() ?: CareerProfileEntity()
            dao.upsertProfile(p.copy(selectedVehicleId = vehicleId))
        }
    }

    suspend fun unlockVehicle(spec: VehicleSpec): Boolean {
        ensureSeeded()
        val p = dao.getProfileOnce() ?: CareerProfileEntity()
        val existing = dao.getVehicleOnce(spec.id)
        if (existing?.unlocked == true) {
            dao.upsertProfile(p.copy(selectedVehicleId = spec.id))
            return true
        }
        if (p.credits < spec.price) return false
        dao.upsertProfile(p.copy(credits = p.credits - spec.price, selectedVehicleId = spec.id))
        dao.upsertVehicle(
            (existing ?: VehicleUnlockEntity(spec.id, unlocked = true)).copy(unlocked = true)
        )
        return true
    }

    suspend fun upgradeEngine(vehicleId: String): Boolean {
        ensureSeeded()
        val p = dao.getProfileOnce() ?: return false
        val v = dao.getVehicleOnce(vehicleId) ?: return false
        if (!v.unlocked || v.engineLevel >= 5) return false
        val cost = v.engineLevel * 450
        if (p.credits < cost) return false
        dao.upsertProfile(p.copy(credits = p.credits - cost))
        dao.upsertVehicle(v.copy(engineLevel = v.engineLevel + 1))
        return true
    }

    suspend fun upgradeNitro(vehicleId: String): Boolean {
        ensureSeeded()
        val p = dao.getProfileOnce() ?: return false
        val v = dao.getVehicleOnce(vehicleId) ?: return false
        if (!v.unlocked || v.nitroLevel >= 5) return false
        val cost = v.nitroLevel * 400
        if (p.credits < cost) return false
        dao.upsertProfile(p.copy(credits = p.credits - cost))
        dao.upsertVehicle(v.copy(nitroLevel = v.nitroLevel + 1))
        return true
    }

    suspend fun recordFreeRoamProgress(distanceMeters: Float, driftPoints: Int, bonusCredits: Int) {
        ensureSeeded()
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
    ): MissionResultSummary {
        ensureSeeded()
        val p = dao.getProfileOnce() ?: CareerProfileEntity()
        val medal = when {
            elapsedTimeSec <= mission.goldTimeSec -> MedalTier.GOLD
            elapsedTimeSec <= mission.silverTimeSec -> MedalTier.SILVER
            else -> MedalTier.BRONZE
        }
        val medalBonus = when (medal) {
            MedalTier.GOLD -> (mission.rewardCredits * 0.5f).toInt()
            MedalTier.SILVER -> (mission.rewardCredits * 0.25f).toInt()
            else -> 0
        }
        val driftBonus = (driftScore / 15)
        val totalEarned = mission.rewardCredits + medalBonus + driftBonus

        val existing = dao.getMissionRecordOnce(mission.id)
        val isNewBestTime = existing?.bestTimeSec == null || elapsedTimeSec < existing.bestTimeSec
        val updatedBestTime = if (isNewBestTime) elapsedTimeSec else existing?.bestTimeSec
        val updatedMedal = maxOf(existing?.bestMedalRank ?: 0, medal.rank)
        val updatedBestScore = maxOf(existing?.bestScore ?: 0, driftScore)

        dao.upsertMissionRecord(
            MissionRecordEntity(
                missionId = mission.id,
                bestTimeSec = updatedBestTime,
                bestScore = updatedBestScore,
                bestMedalRank = updatedMedal
            )
        )
        dao.upsertProfile(
            p.copy(
                credits = p.credits + totalEarned,
                totalDistanceMeters = p.totalDistanceMeters + distanceMeters,
                totalDriftScore = p.totalDriftScore + driftScore,
                missionsCompleted = p.missionsCompleted + 1
            )
        )
        return MissionResultSummary(
            mission = mission,
            success = true,
            elapsedTimeSec = elapsedTimeSec,
            medal = medal,
            creditsEarned = totalEarned,
            driftScore = driftScore,
            isNewRecord = isNewBestTime
        )
    }

    fun getTotalStars(records: Map<String, MissionRecordEntity>): Int {
        return MissionCatalog.missions.sumOf { records[it.id]?.bestMedalRank ?: 0 }
    }
}

data class MissionResultSummary(
    val mission: MissionSpec,
    val success: Boolean,
    val elapsedTimeSec: Float,
    val medal: MedalTier,
    val creditsEarned: Int,
    val driftScore: Int,
    val isNewRecord: Boolean
)
