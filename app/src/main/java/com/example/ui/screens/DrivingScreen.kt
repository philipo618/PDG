package com.example.ui.screens

import android.app.Activity
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CareerState
import com.example.data.local.GameSettings
import com.example.data.local.MissionResultSummary
import com.example.game.audio.PdgAudioEngine
import com.example.game.engine.DrivingHudTelemetry
import com.example.game.engine.GameEngine
import com.example.game.missions.MissionCatalog
import com.example.game.missions.MissionProgress
import com.example.game.missions.MissionSpec
import com.example.game.missions.MissionType
import com.example.game.physics.VehiclePhysicsState
import com.example.ui.PdgUiStrings
import com.example.ui.components.DrivingHudOverlay
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.TextPrimary

@Composable
fun DrivingScreen(
    missionId: String,
    career: CareerState,
    settings: GameSettings,
    strings: PdgUiStrings,
    audioEngine: PdgAudioEngine,
    missionResult: MissionResultSummary?,
    hasNextMission: Boolean,
    onMissionOutcome: (Boolean, MissionProgress, VehiclePhysicsState) -> Unit,
    onFreeRoamCommit: (Float, Int) -> Unit,
    onCameraCyclePersist: (com.example.data.local.CameraViewMode) -> Unit,
    onClearResult: () -> Unit,
    onNavigateMission: (String) -> Unit,
    onReturnToGarage: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val initialMission = remember(missionId) { MissionCatalog.byId(missionId) }

    var engineRef by remember { mutableStateOf<GameEngine?>(null) }
    var isPaused by remember { mutableStateOf(false) }

    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var wheelSteer by remember { mutableFloatStateOf(0f) }
    var gasHeld by remember { mutableStateOf(false) }
    var brakeHeld by remember { mutableStateOf(false) }
    var handbrakeHeld by remember { mutableStateOf(false) }
    var nitroHeld by remember { mutableStateOf(false) }

    fun syncInputsToEngine() {
        val steer = when {
            leftHeld && !rightHeld -> -1f
            rightHeld && !leftHeld -> 1f
            else -> wheelSteer
        }
        engineRef?.inputController?.update(
            throttle = if (gasHeld) 1f else 0f,
            brake = if (brakeHeld) 1f else 0f,
            steer = steer,
            handbrake = handbrakeHeld,
            nitro = nitroHeld
        )
    }

    fun clearTouchInputs() {
        leftHeld = false
        rightHeld = false
        wheelSteer = 0f
        gasHeld = false
        brakeHeld = false
        handbrakeHeld = false
        nitroHeld = false
        engineRef?.inputController?.reset()
    }

    // Immersive fullscreen driving mode
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler {
        if (missionResult == null) {
            isPaused = !isPaused
            if (isPaused) {
                clearTouchInputs()
                engineRef?.pause()
            } else {
                engineRef?.start()
            }
        }
    }

    LaunchedEffect(settings) {
        engineRef?.updateSettings(settings)
    }

    LaunchedEffect(missionResult) {
        if (missionResult != null) {
            clearTouchInputs()
            engineRef?.pause()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!isPaused && missionResult == null) engineRef?.start()
                Lifecycle.Event.ON_PAUSE -> {
                    clearTouchInputs()
                    engineRef?.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val st = engineRef?.physics?.state
            if (initialMission.type == MissionType.FREE_ROAM && st != null) {
                onFreeRoamCommit(st.totalDistanceMeters, st.driftScore)
            }
            engineRef?.release()
            engineRef = null
        }
    }

    val telemetry by (engineRef?.telemetry?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(DrivingHudTelemetry()) })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                SurfaceView(ctx).also { sv ->
                    val upgrades = career.vehicleUpgrades[career.selectedVehicle.id]
                    val eng = GameEngine(
                        context = context,
                        surfaceView = sv,
                        audioEngine = audioEngine,
                        activeVehicleSpec = career.selectedVehicle,
                        initialUpgrades = upgrades,
                        initialMission = initialMission,
                        initialSettings = settings,
                        onMissionOutcome = onMissionOutcome
                    )
                    engineRef = eng
                    eng.start()
                }
            }
        )

        if (!telemetry.isWorldReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightAsphalt.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = ElectricCyan)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.loading_city),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
            }
        } else {
            DrivingHudOverlay(
                telemetry = telemetry,
                settings = settings,
                strings = strings,
                isPaused = isPaused,
                missionResult = missionResult,
                hasNextMission = hasNextMission,
                onLeftHold = { held -> leftHeld = held; syncInputsToEngine() },
                onRightHold = { held -> rightHeld = held; syncInputsToEngine() },
                onWheelSteer = { v -> wheelSteer = v; syncInputsToEngine() },
                onGasHold = { held -> gasHeld = held; syncInputsToEngine() },
                onBrakeHold = { held -> brakeHeld = held; syncInputsToEngine() },
                onHandbrakeHold = { held -> handbrakeHeld = held; syncInputsToEngine() },
                onNitroHold = { held -> nitroHeld = held; syncInputsToEngine() },
                onPauseToggle = {
                    isPaused = !isPaused
                    if (isPaused) {
                        clearTouchInputs()
                        engineRef?.pause()
                    } else {
                        engineRef?.start()
                    }
                },
                onCycleCamera = {
                    engineRef?.cycleCameraMode()?.let(onCameraCyclePersist)
                },
                onResetStuckCar = {
                    clearTouchInputs()
                    engineRef?.recoverStuckCar()
                },
                onToggleOnFoot = {
                    clearTouchInputs()
                    engineRef?.toggleOnFootMode()
                },
                onToggleHeadlights = {
                    engineRef?.toggleHeadlights()
                },
                onToggleLeftSignal = {
                    engineRef?.toggleLeftIndicator()
                },
                onToggleRightSignal = {
                    engineRef?.toggleRightIndicator()
                },
                onRestartMission = {
                    onClearResult()
                    isPaused = false
                    clearTouchInputs()
                    val upgrades = career.vehicleUpgrades[career.selectedVehicle.id]
                    engineRef?.startSession(initialMission, career.selectedVehicle, upgrades)
                    engineRef?.start()
                },
                onNextMission = {
                    onClearResult()
                    val list = MissionCatalog.missions
                    val idx = list.indexOfFirst { it.id == initialMission.id }
                    val nextM: MissionSpec? = if (idx in 0 until list.lastIndex) list[idx + 1] else null
                    if (nextM != null) {
                        onNavigateMission(nextM.id)
                    } else {
                        onExitToMenu()
                    }
                },
                onReturnToGarage = {
                    onClearResult()
                    onReturnToGarage()
                },
                onExitToMenu = {
                    onClearResult()
                    onExitToMenu()
                }
            )
        }
    }
}
