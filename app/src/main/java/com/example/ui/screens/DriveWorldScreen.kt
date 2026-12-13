package com.example.ui.screens

import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.CareerState
import com.example.data.local.GameSettings
import com.example.data.local.MissionResultSummary
import com.example.data.model.MissionCatalog
import com.example.engine.DrivingSimulation
import com.example.engine.FilamentWorldRenderer
import com.example.ui.GameViewModel
import com.example.ui.components.DrivingHudOverlay
import com.example.ui.theme.CardBorderCarbon
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldFuel
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.NitroCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DriveWorldScreen(
    missionId: String,
    viewModel: GameViewModel,
    careerState: CareerState,
    settings: GameSettings,
    telemetry: com.example.engine.PlayerTelemetry,
    missionProgress: com.example.engine.MissionProgress,
    missionResult: MissionResultSummary?,
    loadProgress: Float,
    isWorldReady: Boolean,
    isPaused: Boolean,
    onExitToHub: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mission = remember(missionId) { MissionCatalog.byId(missionId) }

    val selectedVehicle = careerState.selectedVehicle
    val upgradeEntity = careerState.vehicleUpgrades[selectedVehicle.id]
    val engineLevel = upgradeEntity?.engineLevel ?: 1
    val nitroLevel = upgradeEntity?.nitroLevel ?: 1

    val simulation = remember(missionId) {
        DrivingSimulation(
            vehicleSpec = selectedVehicle,
            engineLevel = engineLevel,
            nitroLevel = nitroLevel,
            mission = mission
        )
    }

    LaunchedEffect(missionId) {
        viewModel.startMissionRun(mission)
        viewModel.onWorldLoadProgress(0f, false)
    }

    var rendererRef by remember { mutableStateOf<FilamentWorldRenderer?>(null) }

    // Touch input states
    var steerLeft by remember { mutableStateOf(false) }
    var steerRight by remember { mutableStateOf(false) }
    var sliderSteer by remember { mutableFloatStateOf(0f) }
    var gasPressed by remember { mutableStateOf(false) }
    var brakePressed by remember { mutableStateOf(false) }
    var nitroPressed by remember { mutableStateOf(false) }
    var handbrakePressed by remember { mutableStateOf(false) }

    LaunchedEffect(
        steerLeft, steerRight, sliderSteer,
        gasPressed, brakePressed, nitroPressed, handbrakePressed,
        settings
    ) {
        rendererRef?.setInputs(
            viewModel.buildCombinedInputs(
                steerLeft = steerLeft,
                steerRight = steerRight,
                sliderSteer = sliderSteer,
                gas = gasPressed,
                brake = brakePressed,
                nitro = nitroPressed,
                handbrake = handbrakePressed
            )
        )
    }

    LaunchedEffect(settings.cameraMode) {
        rendererRef?.setCameraMode(settings.cameraMode)
    }

    LaunchedEffect(settings.graphicsQuality) {
        rendererRef?.applyQuality(settings.graphicsQuality)
    }

    LaunchedEffect(isPaused) {
        rendererRef?.setPaused(isPaused)
    }

    LaunchedEffect(selectedVehicle.id) {
        rendererRef?.switchPlayerVehicle(selectedVehicle)
    }

    BackHandler {
        if (missionResult != null || missionProgress.failed) {
            viewModel.flushFreeRoamStatsOnExit()
            onExitToHub()
        } else {
            viewModel.setPaused(!isPaused)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> rendererRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> rendererRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.flushFreeRoamStatsOnExit()
            rendererRef?.destroy()
            rendererRef = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real-time 3D Filament City Surface
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                SurfaceView(ctx).also { sv ->
                    val renderer = FilamentWorldRenderer(
                        context = context,
                        surfaceView = sv,
                        simulation = simulation,
                        onTelemetryFrame = { p, m, bonus ->
                            viewModel.onTelemetryUpdate(p, m, bonus)
                        },
                        onLoadProgress = { prog, ready ->
                            viewModel.onWorldLoadProgress(prog, ready)
                        }
                    )
                    renderer.setCameraMode(settings.cameraMode)
                    renderer.applyQuality(settings.graphicsQuality)
                    renderer.loadWorld(selectedVehicle)
                    renderer.onResume()
                    rendererRef = renderer
                }
            }
        )

        // HUD Controls & Telemetry Overlay
        if (isWorldReady) {
            DrivingHudOverlay(
                telemetry = telemetry,
                missionProgress = missionProgress,
                credits = careerState.credits,
                settings = settings,
                aiCars = simulation.aiCars,
                onSteerLeftChange = { steerLeft = it },
                onSteerRightChange = { steerRight = it },
                onSliderSteerChange = { sliderSteer = it },
                onGasChange = { gasPressed = it },
                onBrakeChange = { brakePressed = it },
                onNitroChange = { nitroPressed = it },
                onHandbrakeChange = { handbrakePressed = it },
                onCycleCamera = { viewModel.cycleCameraMode() },
                onPauseClick = { viewModel.setPaused(true) }
            )
        }

        // Loading Overlay while 14 GLB models mount into Filament Scene
        if (!isWorldReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightAsphalt.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(32.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(DeepCarbon)
                        .border(1.dp, CardBorderCarbon, RoundedCornerShape(22.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = mission.title.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ElectricCyan
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Streaming 3D roads, city blocks & ${selectedVehicle.name}…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(18.dp))
                    LinearProgressIndicator(
                        progress = { loadProgress.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = NitroCoral,
                        trackColor = MidnightAsphalt
                    )
                }
            }
        }

        // Pause Overlay Dialog
        if (isPaused && missionResult == null && !missionProgress.failed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightAsphalt.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(DeepCarbon)
                        .border(1.5.dp, CardBorderCarbon, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "RACE PAUSED",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = { viewModel.setPaused(false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("resume_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NitroCoral),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("RESUME DRIVE", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            simulation.reset(selectedVehicle, engineLevel, nitroLevel, mission)
                            viewModel.startMissionRun(mission)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restart_run_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("RESTART RUN", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.setPaused(false)
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pause_settings_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("CONTROLS & CAMERA", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.flushFreeRoamStatsOnExit()
                            onExitToHub()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("exit_to_hub_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("RETURN TO HUB", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                }
            }
        }

        // Mission Completed Result Dialog
        if (missionResult != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightAsphalt.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(DeepCarbon)
                        .border(1.5.dp, ChampionshipGold.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Mission complete",
                        tint = ChampionshipGold,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${missionResult.medal.label.uppercase()} MEDAL!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ChampionshipGold
                    )
                    Text(
                        text = missionResult.mission.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(16.dp))

                    ResultRow("Finish Time", String.format("%.2fs", missionResult.elapsedTimeSec))
                    ResultRow("Drift Score", "${missionResult.driftScore} pts")
                    ResultRow("Credits Earned", "+$${missionResult.creditsEarned}", EmeraldFuel)

                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                simulation.reset(selectedVehicle, engineLevel, nitroLevel, mission)
                                viewModel.startMissionRun(mission)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("RETRY", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = onExitToHub,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_hub_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NitroCoral),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("HUB", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Mission Failed Dialog
        if (missionProgress.failed && missionResult == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightAsphalt.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(DeepCarbon)
                        .border(1.5.dp, CrimsonAlert, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = "Mission failed",
                        tint = CrimsonAlert,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "MISSION FAILED",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrimsonAlert
                    )
                    Text(
                        text = missionProgress.failureReason,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExitToHub,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("HUB", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                simulation.reset(selectedVehicle, engineLevel, nitroLevel, mission)
                                viewModel.startMissionRun(mission)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NitroCoral),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("RETRY", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = valueColor)
    }
}
