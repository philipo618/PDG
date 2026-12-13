package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PdgApplication
import com.example.data.local.CameraViewMode
import com.example.data.local.CareerState
import com.example.data.local.GameSettings
import com.example.data.local.GraphicsQuality
import com.example.data.local.MissionResultSummary
import com.example.data.local.SteeringMode
import com.example.data.model.MissionCatalog
import com.example.data.model.MissionSpec
import com.example.data.model.VehicleSpec
import com.example.engine.DrivingInputs
import com.example.engine.MissionProgress
import com.example.engine.PlayerTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PdgApplication
    private val repo = app.careerRepository
    private val settingsStore = app.settingsStore

    val careerState: StateFlow<CareerState> = repo.careerStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CareerState())

    val settings: StateFlow<GameSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    private val _telemetry = MutableStateFlow(PlayerTelemetry())
    val telemetry: StateFlow<PlayerTelemetry> = _telemetry.asStateFlow()

    private val _missionProgress = MutableStateFlow(
        MissionProgress(mission = MissionCatalog.FREE_ROAM)
    )
    val missionProgress: StateFlow<MissionProgress> = _missionProgress.asStateFlow()

    private val _missionResult = MutableStateFlow<MissionResultSummary?>(null)
    val missionResult: StateFlow<MissionResultSummary?> = _missionResult.asStateFlow()

    private val _loadProgress = MutableStateFlow(0f)
    val loadProgress: StateFlow<Float> = _loadProgress.asStateFlow()

    private val _isWorldReady = MutableStateFlow(false)
    val isWorldReady: StateFlow<Boolean> = _isWorldReady.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _garageMessage = MutableStateFlow<String?>(null)
    val garageMessage: StateFlow<String?> = _garageMessage.asStateFlow()

    private var missionRecordedForRun = false
    private var lastReportedDist = 0f
    private var lastReportedDrift = 0

    fun onWorldLoadProgress(progress: Float, ready: Boolean) {
        _loadProgress.value = progress
        _isWorldReady.value = ready
    }

    fun startMissionRun(mission: MissionSpec) {
        missionRecordedForRun = false
        lastReportedDist = 0f
        lastReportedDrift = 0
        _missionResult.value = null
        _isPaused.value = false
        _missionProgress.value = MissionProgress(
            mission = mission,
            remainingSec = mission.timeLimitSec
        )
    }

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
    }

    fun onTelemetryUpdate(player: PlayerTelemetry, progress: MissionProgress, freeRoamBonusCash: Int) {
        _telemetry.value = player
        _missionProgress.value = progress

        if (freeRoamBonusCash > 0) {
            val deltaDist = (player.distanceMeters - lastReportedDist).coerceAtLeast(0f)
            val deltaDrift = (player.totalDriftScore - lastReportedDrift).coerceAtLeast(0)
            lastReportedDist = player.distanceMeters
            lastReportedDrift = player.totalDriftScore
            viewModelScope.launch {
                repo.recordFreeRoamProgress(deltaDist, deltaDrift, freeRoamBonusCash)
            }
        }

        if (progress.completed && !missionRecordedForRun) {
            missionRecordedForRun = true
            viewModelScope.launch {
                val summary = repo.recordMissionComplete(
                    mission = progress.mission,
                    elapsedTimeSec = progress.elapsedSec,
                    driftScore = player.totalDriftScore + player.currentDriftPoints,
                    distanceMeters = player.distanceMeters
                )
                _missionResult.value = summary
            }
        }
    }

    fun flushFreeRoamStatsOnExit() {
        val player = _telemetry.value
        val deltaDist = (player.distanceMeters - lastReportedDist).coerceAtLeast(0f)
        val deltaDrift = (player.totalDriftScore - lastReportedDrift).coerceAtLeast(0)
        if (deltaDist > 5f || deltaDrift > 0) {
            lastReportedDist = player.distanceMeters
            lastReportedDrift = player.totalDriftScore
            viewModelScope.launch {
                repo.recordFreeRoamProgress(deltaDist, deltaDrift, 0)
            }
        }
    }

    fun selectOrUnlockVehicle(spec: VehicleSpec) {
        viewModelScope.launch {
            val unlocked = careerState.value.unlockedVehicleIds.contains(spec.id)
            if (unlocked) {
                repo.selectVehicle(spec.id)
                _garageMessage.value = "${spec.name} selected for street runs"
            } else {
                val ok = repo.unlockVehicle(spec)
                _garageMessage.value = if (ok) {
                    "Unlocked ${spec.name}!"
                } else {
                    "Need $${spec.price - careerState.value.credits} more Credits"
                }
            }
        }
    }

    fun upgradeEngine(vehicleId: String) {
        viewModelScope.launch {
            val ok = repo.upgradeEngine(vehicleId)
            _garageMessage.value = if (ok) "Engine tuned!" else "Insufficient credits or max level"
        }
    }

    fun upgradeNitro(vehicleId: String) {
        viewModelScope.launch {
            val ok = repo.upgradeNitro(vehicleId)
            _garageMessage.value = if (ok) "Nitro capacity boosted!" else "Insufficient credits or max level"
        }
    }

    fun clearGarageMessage() {
        _garageMessage.value = null
    }

    fun setSteeringMode(mode: SteeringMode) {
        viewModelScope.launch { settingsStore.setSteeringMode(mode) }
    }

    fun cycleCameraMode() {
        val all = CameraViewMode.entries
        val next = all[(settings.value.cameraMode.ordinal + 1) % all.size]
        viewModelScope.launch { settingsStore.setCameraMode(next) }
    }

    fun setCameraMode(mode: CameraViewMode) {
        viewModelScope.launch { settingsStore.setCameraMode(mode) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch { settingsStore.setGraphicsQuality(quality) }
    }

    fun setShowMinimap(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowMinimap(show) }
    }

    fun setAutoAccelerate(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoAccelerate(enabled) }
    }

    fun buildCombinedInputs(
        steerLeft: Boolean,
        steerRight: Boolean,
        sliderSteer: Float,
        gas: Boolean,
        brake: Boolean,
        nitro: Boolean,
        handbrake: Boolean
    ): DrivingInputs {
        val currentSettings = settings.value
        val steer = when (currentSettings.steeringMode) {
            SteeringMode.BUTTONS -> {
                var s = 0f
                if (steerLeft) s -= 1f
                if (steerRight) s += 1f
                s
            }
            SteeringMode.WHEEL -> sliderSteer.coerceIn(-1f, 1f)
        }
        val throttle = if (gas || (currentSettings.autoAccelerate && !brake)) 1f else 0f
        return DrivingInputs(
            throttle = throttle,
            brake = if (brake) 1f else 0f,
            steer = steer,
            nitro = nitro,
            handbrake = handbrake
        )
    }
}
