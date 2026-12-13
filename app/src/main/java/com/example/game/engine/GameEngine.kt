package com.example.game.engine

import android.content.Context
import android.view.Choreographer
import android.view.SurfaceView
import com.example.data.local.CameraViewMode
import com.example.data.local.GameSettings
import com.example.data.local.VehicleUnlockEntity
import com.example.data.local.WeatherMode
import com.example.game.audio.PdgAudioEngine
import com.example.game.camera.CameraController
import com.example.game.controls.InputController
import com.example.game.controls.TiltSteeringSensor
import com.example.game.missions.MissionCatalog
import com.example.game.missions.MissionManager
import com.example.game.missions.MissionProgress
import com.example.game.missions.MissionSpec
import com.example.game.physics.ArcadeVehiclePhysics
import com.example.game.physics.VehiclePhysicsState
import com.example.game.rendering.DrivingWorldScene
import com.example.game.rendering.FilamentEngineHost
import com.example.game.rendering.GlbAssetLoader
import com.example.game.scene.SceneGraphManager
import com.example.game.vehicle.VehicleCatalog
import com.example.game.vehicle.VehicleController
import com.example.game.vehicle.VehicleCustomizationCatalog
import com.example.game.vehicle.VehicleSpec
import com.example.game.world.TrafficAndPedestrianSim
import com.example.game.world.TrafficSignalPhase
import com.example.game.world.WorldEnvironmentManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class EngineLifecycleState {
    UNINITIALIZED,
    READY,
    RUNNING,
    PAUSED,
    RELEASED
}

data class MinimapBlip(
    val x: Float,
    val z: Float,
    val isCheckpoint: Boolean = false,
    val isPetrol: Boolean = false,
    val isRacer: Boolean = false
)

data class DrivingHudTelemetry(
    val isWorldReady: Boolean = false,
    val vehicleState: VehiclePhysicsState = VehiclePhysicsState(),
    val missionProgress: MissionProgress = MissionProgress(MissionCatalog.FREE_ROAM),
    val signalPhase: TrafficSignalPhase = TrafficSignalPhase.GREEN_NS,
    val trafficBlips: List<MinimapBlip> = emptyList(),
    val pedestrianFallbackActive: Boolean = false,
    val activeVehicleName: String = VehicleCatalog.APEX_GT_R8.name,
    val activeStreetName: String = "Samora Avenue • Dar es Salaam",
    val weatherMode: WeatherMode = WeatherMode.CLEAR
)

/**
 * Core GameEngine coordinator integrating Google Filament 3D rendering, instanced Tanzanian urban world,
 * fixed-timestep vehicle physics & collision solver, weather, dynamic lighting, AI traffic, and procedural audio.
 */
class GameEngine(
    context: Context,
    surfaceView: SurfaceView,
    private val audioEngine: PdgAudioEngine,
    private var activeVehicleSpec: VehicleSpec = VehicleCatalog.APEX_GT_R8,
    initialUpgrades: VehicleUnlockEntity? = null,
    initialMission: MissionSpec = MissionCatalog.FREE_ROAM,
    initialSettings: GameSettings = GameSettings(),
    private val onMissionOutcome: (completed: Boolean, progress: MissionProgress, physicsState: VehiclePhysicsState) -> Unit = { _, _, _ -> }
) {
    val host = FilamentEngineHost(surfaceView, isDaylightOutdoor = true)
    val assetLoader = GlbAssetLoader(context, host.engine)
    val sceneGraph = SceneGraphManager(host.engine, host.scene)
    val cameraController = CameraController()
    val inputController = InputController()
    val tiltSensor = TiltSteeringSensor(context)
    val physics = ArcadeVehiclePhysics(activeVehicleSpec, initialUpgrades ?: VehicleUnlockEntity(activeVehicleSpec.id, true))
    val vehicleController = VehicleController(activeVehicleSpec, physics)
    val missionManager = MissionManager()
    val worldManager = WorldEnvironmentManager()
    val trafficSim = TrafficAndPedestrianSim()
    val worldScene = DrivingWorldScene(assetLoader, sceneGraph, host.engine)

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val choreographer = Choreographer.getInstance()

    private val _telemetry = MutableStateFlow(
        DrivingHudTelemetry(
            activeVehicleName = activeVehicleSpec.name,
            missionProgress = missionManager.state,
            weatherMode = initialSettings.weatherMode
        )
    )
    val telemetry: StateFlow<DrivingHudTelemetry> = _telemetry.asStateFlow()

    var lifecycleState: EngineLifecycleState = EngineLifecycleState.READY
        private set

    var settings: GameSettings = initialSettings
        private set

    private var lastFrameNanos = 0L
    private var hudPublishAccum = 0f
    private var beaconSpinDeg = 0f
    private var worldLoaded = false
    private var outcomeReported = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (lifecycleState == EngineLifecycleState.RELEASED) return
            choreographer.postFrameCallback(this)

            val dt = if (lastFrameNanos == 0L) 0.016f
            else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
            lastFrameNanos = frameTimeNanos

            stepFrame(dt, frameTimeNanos)
        }
    }

    init {
        host.applyQuality(initialSettings.graphicsQuality)
        host.applyWeather(initialSettings.weatherMode)
        audioEngine.applyVolumeSettings(
            enabled = initialSettings.soundEnabled,
            engineVol = initialSettings.engineVolume,
            sfxVol = initialSettings.sfxVolume
        )
        startSession(initialMission, activeVehicleSpec, initialUpgrades)

        scope.launch {
            worldScene.mountCityAndActors(
                quality = settings.graphicsQuality,
                playerSpec = activeVehicleSpec,
                trafficAgents = trafficSim.trafficAgents,
                pedestrians = trafficSim.pedestrianAgents,
                onPlayerLoaded = { asset, wheels, roofSign, lamps ->
                    vehicleController.bindAsset(host.engine, asset)
                    vehicleController.bindProceduralAttachments(wheels, roofSign, lamps)
                    vehicleController.syncVisuals(host.engine, sceneGraph, asset, 0.016f)
                }
            )
            worldLoaded = true
            publishTelemetry()
        }
    }

    fun startSession(
        mission: MissionSpec,
        vehicle: VehicleSpec,
        upgrades: VehicleUnlockEntity?
    ) {
        activeVehicleSpec = vehicle
        outcomeReported = false
        val paintColor = VehicleCustomizationCatalog.colorById(
            upgrades?.paintColorId?.takeIf { it.isNotBlank() } ?: vehicle.defaultPaintColorId
        )
        val paintFinish = VehicleCustomizationCatalog.finishById(
            upgrades?.paintFinishId?.takeIf { it.isNotBlank() } ?: vehicle.defaultPaintFinishId
        )
        vehicleController.updateSpec(vehicle)
        vehicleController.setAppearance(paintColor, paintFinish)

        physics.reset(
            spec = vehicle,
            upgradeEntity = upgrades,
            spawnX = mission.spawnX,
            spawnZ = mission.spawnZ,
            yawDeg = mission.spawnYawDeg,
            weatherMode = settings.weatherMode
        )
        worldScene.playerAsset?.let { asset ->
            vehicleController.bindAsset(host.engine, asset)
        }
        worldScene.tireEffectsPool.resetVisuals()
        missionManager.startMission(mission)
        trafficSim.reset(includeRivalRacers = mission.hasRivals)
        cameraController.reset()
        inputController.reset()
        publishTelemetry()
    }

    fun updateSettings(newSettings: GameSettings) {
        val weatherChanged = newSettings.weatherMode != settings.weatherMode
        settings = newSettings
        host.applyQuality(newSettings.graphicsQuality)
        if (weatherChanged) {
            host.applyWeather(newSettings.weatherMode)
            physics.setWeather(newSettings.weatherMode)
        }
        audioEngine.applyVolumeSettings(
            enabled = newSettings.soundEnabled,
            engineVol = newSettings.engineVolume,
            sfxVol = newSettings.sfxVolume
        )
        if (lifecycleState == EngineLifecycleState.RUNNING &&
            newSettings.steeringMode == com.example.data.local.SteeringMode.TILT
        ) {
            tiltSensor.start()
        } else {
            tiltSensor.stop()
        }
        publishTelemetry()
    }

    fun cycleCameraMode(): CameraViewMode {
        val modes = CameraViewMode.entries
        val next = modes[(modes.indexOf(settings.cameraMode) + 1) % modes.size]
        settings = settings.copy(cameraMode = next)
        return next
    }

    fun toggleHeadlights() {
        physics.toggleHeadlights()
        publishTelemetry()
    }

    fun toggleLeftIndicator() {
        physics.toggleLeftSignal()
        publishTelemetry()
    }

    fun toggleRightIndicator() {
        physics.toggleRightSignal()
        publishTelemetry()
    }

    fun recoverStuckCar() {
        physics.resetToNearestRoad()
        cameraController.reset()
        publishTelemetry()
    }

    fun toggleOnFootMode(): Boolean {
        val changed = if (!physics.state.isOnFoot) {
            physics.exitVehicle()
        } else {
            physics.enterVehicle()
        }
        if (changed) {
            cameraController.reset()
            inputController.reset()
            publishTelemetry()
        }
        return changed
    }

    fun start() {
        if (lifecycleState == EngineLifecycleState.RELEASED) return
        if (lifecycleState != EngineLifecycleState.RUNNING) {
            lifecycleState = EngineLifecycleState.RUNNING
            lastFrameNanos = 0L
            choreographer.removeFrameCallback(frameCallback)
            choreographer.postFrameCallback(frameCallback)
            audioEngine.startLoop()
            if (settings.steeringMode == com.example.data.local.SteeringMode.TILT) {
                tiltSensor.start()
            }
        }
    }

    fun pause() {
        if (lifecycleState == EngineLifecycleState.RUNNING) {
            lifecycleState = EngineLifecycleState.PAUSED
            choreographer.removeFrameCallback(frameCallback)
            inputController.reset()
            tiltSensor.stop()
            audioEngine.pauseLoop()
        }
    }

    fun stepFrame(dt: Float, frameTimeNanos: Long) {
        if (lifecycleState == EngineLifecycleState.RUNNING && worldLoaded) {
            val rawInput = inputController.currentInput
            val effectiveSteer = if (settings.steeringMode == com.example.data.local.SteeringMode.TILT) {
                tiltSensor.steerValue
            } else {
                rawInput.steer
            }
            val effectiveThrottle = if (settings.autoAccelerate && rawInput.brake < 0.1f) {
                maxOf(rawInput.throttle, 0.85f)
            } else {
                rawInput.throttle
            }
            val effectiveInput = rawInput.copy(
                throttle = effectiveThrottle,
                steer = effectiveSteer
            )

            trafficSim.step(dt, physics.state.x, physics.state.z)
            physics.step(
                dtRaw = dt,
                input = effectiveInput,
                steeringSensitivity = settings.steeringSensitivity,
                trafficColliders = trafficSim.colliders(),
                pedestrianCapsules = trafficSim.pedestrianCapsules(),
                weatherMode = settings.weatherMode
            )

            val st = physics.state
            if (st.lastImpactIntensity > 0.18f) {
                audioEngine.playCollision(st.lastImpactIntensity)
            }
            if (st.isOnFoot) {
                audioEngine.updateTelemetry(
                    rpmNorm = 0.12f,
                    throttle = 0f,
                    isDrifting = false,
                    isNitro = false
                )
            } else {
                audioEngine.updateTelemetry(
                    rpmNorm = st.rpmNorm,
                    throttle = effectiveInput.throttle,
                    isDrifting = st.isDrifting,
                    isNitro = st.isNitroActive
                )
            }

            val activeX = if (st.isOnFoot) st.charX else st.x
            val activeZ = if (st.isOnFoot) st.charZ else st.z
            val activeYaw = if (st.isOnFoot) st.charYawDeg else st.yawDeg

            val prevCheckpoint = missionManager.state.checkpointIndex
            val nitroReward = missionManager.update(
                dt = dt,
                playerX = activeX,
                playerZ = activeZ,
                playerYawDeg = activeYaw,
                effectiveDriftScore = st.driftScore
            )
            if (nitroReward > 0f) {
                physics.addNitro(nitroReward)
                audioEngine.playCheckpointCleared()
            } else if (missionManager.state.checkpointIndex > prevCheckpoint) {
                audioEngine.playCheckpointCleared()
            }

            if (!outcomeReported && (missionManager.state.completed || missionManager.state.failed)) {
                outcomeReported = true
                audioEngine.playMissionFinished(missionManager.state.completed)
                onMissionOutcome(missionManager.state.completed, missionManager.state, st)
            }

            beaconSpinDeg = (beaconSpinDeg + 55f * dt) % 360f
            worldScene.playerAsset?.let { pAsset ->
                vehicleController.syncVisuals(host.engine, sceneGraph, pAsset, dt)
            }
            worldScene.updateDynamicActors(
                dt = dt,
                mission = missionManager.state.mission,
                checkpointIndex = missionManager.state.checkpointIndex,
                beaconSpinDeg = beaconSpinDeg,
                trafficAgents = trafficSim.trafficAgents,
                pedestrians = trafficSim.pedestrianAgents,
                playerState = st,
                playerSpec = activeVehicleSpec,
                signalPhase = trafficSim.signalPhase
            )
            val targetFov = cameraController.updateFollowCamera(
                camera = host.camera,
                target = st,
                mode = settings.cameraMode,
                dt = dt
            )
            host.setFovDeg(targetFov)

            hudPublishAccum += dt
            if (hudPublishAccum >= 0.05f) {
                hudPublishAccum = 0f
                publishTelemetry()
            }
        } else {
            val st = physics.state
            val targetFov = cameraController.updateFollowCamera(
                camera = host.camera,
                target = st,
                mode = settings.cameraMode,
                dt = 0.016f
            )
            host.setFovDeg(targetFov)
        }

        host.renderFrame(frameTimeNanos)
    }

    private fun publishTelemetry() {
        val st = physics.state
        val street = when {
            st.z < -22f -> "Mwenge - Masaki Coastal Blvd"
            st.z > 22f -> "Kariakoo - Ubungo Strip"
            kotlin.math.abs(st.x) < 12f && kotlin.math.abs(st.z) < 12f -> "Central 4-Way Plaza"
            else -> "Samora Avenue • Dar es Salaam"
        }
        _telemetry.value = DrivingHudTelemetry(
            isWorldReady = worldLoaded,
            vehicleState = st,
            missionProgress = missionManager.state,
            signalPhase = trafficSim.signalPhase,
            trafficBlips = trafficSim.trafficAgents.map {
                MinimapBlip(x = it.x, z = it.z, isRacer = it.isRacer)
            },
            pedestrianFallbackActive = worldScene.pedestrianFallbackTriggered,
            activeVehicleName = activeVehicleSpec.name,
            activeStreetName = street,
            weatherMode = settings.weatherMode
        )
    }

    fun release() {
        if (lifecycleState == EngineLifecycleState.RELEASED) return
        lifecycleState = EngineLifecycleState.RELEASED
        choreographer.removeFrameCallback(frameCallback)
        tiltSensor.stop()
        inputController.reset()
        audioEngine.pauseLoop()
        scope.cancel()
        worldScene.release()
        sceneGraph.clearTracked().forEach { assetLoader.destroyAsset(it) }
        assetLoader.destroy()
        host.destroy()
    }
}
