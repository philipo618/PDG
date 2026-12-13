package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppLanguage
import com.example.data.local.CameraViewMode
import com.example.data.local.GameSettings
import com.example.data.local.MissionResultSummary
import com.example.data.local.SteeringMode
import com.example.game.engine.DrivingHudTelemetry
import com.example.game.missions.MedalTier
import com.example.game.missions.MissionType
import com.example.game.physics.VehicleDamageTier
import com.example.game.world.CityWorldLayout
import com.example.game.world.TrafficSignalPhase
import com.example.ui.PdgUiStrings
import com.example.ui.screens.formatTimeSec
import com.example.ui.theme.CardBorderCarbon
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldFuel
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.NitroCoral
import com.example.ui.theme.RacingBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DrivingHudOverlay(
    telemetry: DrivingHudTelemetry,
    settings: GameSettings,
    strings: PdgUiStrings,
    isPaused: Boolean,
    missionResult: MissionResultSummary?,
    hasNextMission: Boolean,
    onLeftHold: (Boolean) -> Unit,
    onRightHold: (Boolean) -> Unit,
    onWheelSteer: (Float) -> Unit,
    onGasHold: (Boolean) -> Unit,
    onBrakeHold: (Boolean) -> Unit,
    onHandbrakeHold: (Boolean) -> Unit,
    onNitroHold: (Boolean) -> Unit,
    onPauseToggle: () -> Unit,
    onCycleCamera: () -> Unit,
    onResetStuckCar: () -> Unit,
    onToggleOnFoot: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleLeftSignal: () -> Unit,
    onToggleRightSignal: () -> Unit,
    onRestartMission: () -> Unit,
    onNextMission: () -> Unit,
    onReturnToGarage: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val vehicle = telemetry.vehicleState
    val missionState = telemetry.missionProgress
    val mission = missionState.mission
    val showModal = isPaused || missionResult != null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        val isCompactWidth = maxWidth < 680.dp
        val isTabletWidth = maxWidth >= 900.dp
        val edgePad = if (isCompactWidth) 8.dp else 12.dp
        val steerBtnSize = if (isCompactWidth) 62.dp else if (isTabletWidth) 78.dp else 70.dp
        val wheelSize = if (isCompactWidth) 118.dp else if (isTabletWidth) 148.dp else 134.dp
        val minimapSize = if (isCompactWidth) 94.dp else if (isTabletWidth) 126.dp else 112.dp
        val gasWidth = if (isCompactWidth) 66.dp else 74.dp
        val gasHeight = if (isCompactWidth) 86.dp else 96.dp
        val brakeSize = if (isCompactWidth) 58.dp else 64.dp
        val auxBtnSize = if (isCompactWidth) 52.dp else 56.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(edgePad)
        ) {
            // TOP-LEFT: Pause, Camera, Reset, Vehicle Exit/Enter, Headlights & Turn Signals
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudCircleIconButton(
                        icon = Icons.Rounded.Pause,
                        contentDescription = strings.pausedTitle,
                        testTag = "hud_pause_button",
                        onClick = onPauseToggle
                    )
                    HudCircleIconButton(
                        icon = Icons.Rounded.Cameraswitch,
                        contentDescription = strings.cameraLabel,
                        testTag = "hud_camera_button",
                        badgeText = when (settings.cameraMode) {
                            CameraViewMode.CHASE -> "FAR"
                            CameraViewMode.CLOSE_CHASE -> "CLS"
                            CameraViewMode.HOOD -> "HOOD"
                        },
                        onClick = onCycleCamera
                    )
                    HudCircleIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = strings.resetCar,
                        testTag = "hud_reset_car_button",
                        onClick = onResetStuckCar
                    )
                    if ((!vehicle.isOnFoot && vehicle.speedKmh < 5f) || (vehicle.isOnFoot && vehicle.isNearParkedVehicle)) {
                        HudCircleIconButton(
                            icon = if (vehicle.isOnFoot) Icons.Rounded.DirectionsCar else Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = if (vehicle.isOnFoot) strings.enterCar else strings.exitCar,
                            testTag = "hud_vehicle_toggle_button",
                            badgeText = if (vehicle.isOnFoot) strings.enterCar else strings.exitCar,
                            onClick = onToggleOnFoot
                        )
                    }
                }

                if (!vehicle.isOnFoot && !showModal) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudCircleIconButton(
                            icon = Icons.Rounded.Highlight,
                            contentDescription = strings.headlightsLabel,
                            testTag = "hud_headlights_button",
                            isActive = vehicle.headlightsOn,
                            activeTint = ChampionshipGold,
                            onClick = onToggleHeadlights
                        )
                        HudCircleIconButton(
                            icon = Icons.Rounded.TurnLeft,
                            contentDescription = "Left Turn Signal",
                            testTag = "hud_left_signal_button",
                            isActive = vehicle.leftSignalOn,
                            activeTint = WarningAmber,
                            onClick = onToggleLeftSignal
                        )
                        HudCircleIconButton(
                            icon = Icons.Rounded.TurnRight,
                            contentDescription = "Right Turn Signal",
                            testTag = "hud_right_signal_button",
                            isActive = vehicle.rightSignalOn,
                            activeTint = WarningAmber,
                            onClick = onToggleRightSignal
                        )
                    }
                }
            }

            // TOP-CENTER: Timer, Tanzanian Signpost, Surface/Weather Status & Event Pills
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mission.type != MissionType.FREE_ROAM) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MidnightAsphalt.copy(alpha = 0.84f))
                                .border(1.dp, ChampionshipGold.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = formatTimeSec(missionState.remainingSec),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (missionState.remainingSec < 12f) CrimsonAlert else TextPrimary
                            )
                        }
                    }

                    val surfaceText = if (settings.language == AppLanguage.KISWAHILI) {
                        vehicle.surfaceType.labelSw
                    } else {
                        vehicle.surfaceType.labelEn
                    }
                    val weatherText = if (settings.language == AppLanguage.KISWAHILI) {
                        telemetry.weatherMode.labelSw
                    } else {
                        telemetry.weatherMode.labelEn
                    }

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0B6B46).copy(alpha = 0.92f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (mission.type == MissionType.FREE_ROAM) telemetry.activeStreetName
                            else "${mission.checkpoints.getOrNull(missionState.checkpointIndex)?.label ?: "Finish"} • ${missionState.distanceToTargetMeters.toInt()}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        val signalColor = when (telemetry.signalPhase) {
                            TrafficSignalPhase.GREEN_NS -> EmeraldFuel
                            TrafficSignalPhase.YELLOW -> WarningAmber
                            TrafficSignalPhase.GREEN_EW -> ElectricCyan
                        }
                        Text(
                            text = if (mission.type == MissionType.FREE_ROAM) {
                                "$surfaceText • $weatherText"
                            } else {
                                "${missionState.checkpointIndex}/${mission.checkpoints.size} • ${
                                    if (settings.language == AppLanguage.KISWAHILI) mission.titleSw else mission.title
                                } • $surfaceText"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = signalColor
                        )
                    }
                }

                if (vehicle.isRefueling) {
                    EventPill(text = strings.repairingBanner, color = EmeraldFuel)
                } else if (vehicle.isDrifting) {
                    EventPill(text = "${strings.drifting} • ${vehicle.driftScore} PTS", color = ChampionshipGold)
                } else if (vehicle.damageTier == VehicleDamageTier.HEAVY) {
                    EventPill(text = strings.damageHeavy, color = CrimsonAlert)
                } else if (missionState.recentEventBanner != null) {
                    EventPill(text = missionState.recentEventBanner, color = ElectricCyan)
                }
            }

            // TOP-RIGHT: Radar Minimap
            if (settings.showMinimap) {
                RadarMinimap(
                    telemetry = telemetry,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(minimapSize)
                )
            }

            // BOTTOM-LEFT: Steering (Arrows / Virtual Steering Wheel / Tilt Indicator)
            if (!showModal) {
                Box(modifier = Modifier.align(Alignment.BottomStart)) {
                    when (settings.steeringMode) {
                        SteeringMode.BUTTONS -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 10.dp else 14.dp)) {
                                HoldActionCircle(
                                    modifier = Modifier.size(steerBtnSize).testTag("hud_steer_left"),
                                    activeColor = ElectricCyan,
                                    onHoldChange = onLeftHold
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Steer Left",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                HoldActionCircle(
                                    modifier = Modifier.size(steerBtnSize).testTag("hud_steer_right"),
                                    activeColor = ElectricCyan,
                                    onHoldChange = onRightHold
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Steer Right",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        }
                        SteeringMode.WHEEL -> {
                            VirtualSteeringWheel(
                                onSteerChange = onWheelSteer,
                                modifier = Modifier.size(wheelSize).testTag("hud_steer_wheel")
                            )
                        }
                        SteeringMode.TILT -> {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MidnightAsphalt.copy(alpha = 0.78f))
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = "TILT ACTIVE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ((vehicle.steerVisualDeg / 28f) * 0.5f + 0.5f).coerceIn(0f, 1f) },
                                    modifier = Modifier.width(105.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = ChampionshipGold,
                                    trackColor = ElevatedCarbon
                                )
                            }
                        }
                    }
                }

                // BOTTOM-CENTER: Speedometer, Gear, RPM, N2O, Fuel & Vehicle Health
                val healthColor = when (vehicle.damageTier) {
                    VehicleDamageTier.NONE -> EmeraldFuel
                    VehicleDamageTier.MINOR -> ChampionshipGold
                    VehicleDamageTier.MODERATE -> WarningAmber
                    VehicleDamageTier.HEAVY -> CrimsonAlert
                }
                val barWidth = if (isCompactWidth) 50.dp else 58.dp
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MidnightAsphalt.copy(alpha = 0.82f))
                        .border(1.dp, CardBorderCarbon, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (vehicle.isOnFoot) "${(vehicle.charSpeedMs * 3.6f).toInt()}" else "${vehicle.speedKmh.toInt()}",
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = if (isCompactWidth) 26.sp else 30.sp),
                            color = TextPrimary
                        )
                        Text(
                            text = "KM/H",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (vehicle.isOnFoot) ElectricCyan else ChampionshipGold)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (vehicle.isOnFoot) "FOOT" else vehicle.gearLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MidnightAsphalt
                            )
                        }
                        if (!vehicle.isOnFoot && vehicle.damageTier != VehicleDamageTier.NONE) {
                            Text(
                                text = when (vehicle.damageTier) {
                                    VehicleDamageTier.MINOR -> strings.damageMinor
                                    VehicleDamageTier.MODERATE -> strings.damageModerate
                                    VehicleDamageTier.HEAVY -> strings.damageHeavy
                                    VehicleDamageTier.NONE -> strings.damageNone
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColor,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniGaugeBar("RPM", vehicle.rpmNorm, NitroCoral, barWidth)
                        MiniGaugeBar("N2O", vehicle.nitroPercent / 100f, ElectricCyan, barWidth)
                        MiniGaugeBar("FUEL", vehicle.fuelPercent / 100f, EmeraldFuel, barWidth)
                        MiniGaugeBar("HP", vehicle.healthPercent / 100f, healthColor, barWidth)
                    }
                }

                // BOTTOM-RIGHT: Gas, Brake, Handbrake, Nitro
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 8.dp else 10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (!vehicle.isOnFoot) {
                        HoldActionCircle(
                            modifier = Modifier.size(auxBtnSize).testTag("hud_handbrake_button"),
                            activeColor = ChampionshipGold,
                            onHoldChange = onHandbrakeHold
                        ) {
                            Text(text = "DRIFT", style = MaterialTheme.typography.labelSmall, color = ChampionshipGold)
                        }
                    }

                    HoldActionCircle(
                        modifier = Modifier.size(brakeSize).testTag("hud_brake_button"),
                        activeColor = CrimsonAlert,
                        onHoldChange = onBrakeHold
                    ) {
                        Text(
                            text = if (vehicle.isOnFoot) "BACK" else "BRK",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HoldActionCircle(
                            modifier = Modifier.size(auxBtnSize).testTag("hud_nitro_button"),
                            activeColor = ElectricCyan,
                            onHoldChange = onNitroHold
                        ) {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = if (vehicle.isOnFoot) "Sprint" else "Nitro Boost",
                                tint = ElectricCyan,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        HoldActionRect(
                            modifier = Modifier.size(width = gasWidth, height = gasHeight).testTag("hud_gas_button"),
                            activeColor = EmeraldFuel,
                            onHoldChange = onGasHold
                        ) {
                            Text(
                                text = if (vehicle.isOnFoot) "WALK" else "GAS",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // PAUSE MODAL OVERLAY
            if (isPaused && missionResult == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MidnightAsphalt.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(340.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(DeepCarbon)
                            .border(2.dp, ElectricCyan, RoundedCornerShape(22.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = strings.pausedTitle, style = MaterialTheme.typography.headlineMedium, color = ChampionshipGold)
                        ModalButton(strings.resume, EmeraldFuel, "pause_resume_button", onPauseToggle, Modifier.fillMaxWidth())
                        ModalButton(strings.restart, RacingBlue, "pause_restart_button", onRestartMission, Modifier.fillMaxWidth())
                        ModalButton(strings.returnToGarage, ElevatedCarbon, "pause_garage_button", onReturnToGarage, Modifier.fillMaxWidth())
                        ModalButton(strings.mainMenu, CrimsonAlert, "pause_menu_button", onExitToMenu, Modifier.fillMaxWidth())
                    }
                }
            }

            // MISSION RESULTS MODAL OVERLAY
            if (missionResult != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MidnightAsphalt.copy(alpha = 0.84f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(420.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(DeepCarbon)
                            .border(2.dp, if (missionResult.success) ChampionshipGold else CrimsonAlert, RoundedCornerShape(22.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (missionResult.success) ChampionshipGold else CrimsonAlert,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (missionResult.success) strings.missionComplete else strings.missionFailed,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (missionResult.success) ChampionshipGold else CrimsonAlert
                        )
                        Text(
                            text = if (settings.language == AppLanguage.KISWAHILI) missionResult.mission.titleSw else missionResult.mission.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ElevatedCarbon)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultStat("TIME", formatTimeSec(missionResult.elapsedTimeSec))
                            ResultStat(
                                "MEDAL",
                                if (missionResult.medal == MedalTier.NONE) "--" else missionResult.medal.label.uppercase(),
                                ChampionshipGold
                            )
                            ResultStat("CREDITS", "+$${missionResult.creditsEarned}", EmeraldFuel)
                        }

                        if (missionResult.rewardAlreadyClaimedNote) {
                            Text(
                                text = "Tier reward previously claimed • Improve medal for bonus!",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ModalButton(strings.retry, RacingBlue, "result_retry_button", onRestartMission, Modifier.weight(1f))
                            if (missionResult.success && hasNextMission) {
                                ModalButton(strings.nextMission, EmeraldFuel, "result_next_button", onNextMission, Modifier.weight(1f))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ModalButton(strings.returnToGarage, ElevatedCarbon, "result_garage_button", onReturnToGarage, Modifier.weight(1f))
                            ModalButton(strings.mainMenu, CrimsonAlert, "result_menu_button", onExitToMenu, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    badgeText: String? = null,
    isActive: Boolean = false,
    activeTint: Color = ElectricCyan,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (isActive) activeTint.copy(alpha = 0.25f) else MidnightAsphalt.copy(alpha = 0.80f))
                .border(1.2.dp, if (isActive) activeTint else CardBorderCarbon, CircleShape)
                .testTag(testTag)
        ) {
            Icon(icon, contentDescription = contentDescription, tint = if (isActive) activeTint else TextPrimary)
        }
        if (badgeText != null) {
            Text(text = badgeText, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        }
    }
}

@Composable
private fun EventPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MidnightAsphalt.copy(alpha = 0.82f))
            .border(1.2.dp, color, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun MiniGaugeBar(label: String, progress: Float, color: Color, width: androidx.compose.ui.unit.Dp = 58.dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.width(width).height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = ElevatedCarbon
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun RadarMinimap(telemetry: DrivingHudTelemetry, modifier: Modifier = Modifier) {
    val st = telemetry.vehicleState
    val mission = telemetry.missionProgress.mission
    val activeCp = mission.checkpoints.getOrNull(telemetry.missionProgress.checkpointIndex)

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MidnightAsphalt.copy(alpha = 0.86f))
            .border(2.dp, ElectricCyan.copy(alpha = 0.75f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val scale = (size.width * 0.44f) / CityWorldLayout.WORLD_LIMIT

            for (coord in CityWorldLayout.intersectionCoords) {
                val gx = cx + coord * scale
                val gy = cy + coord * scale
                drawLine(Color.White.copy(alpha = 0.18f), Offset(gx, 8f), Offset(gx, size.height - 8f), strokeWidth = 3f)
                drawLine(Color.White.copy(alpha = 0.18f), Offset(8f, gy), Offset(size.width - 8f, gy), strokeWidth = 3f)
            }

            for (z in CityWorldLayout.fuelZones) {
                drawCircle(
                    color = EmeraldFuel,
                    radius = 4.dp.toPx(),
                    center = Offset(cx + z.x * scale, cy + z.z * scale)
                )
            }

            for (blip in telemetry.trafficBlips) {
                drawCircle(
                    color = if (blip.isRacer) NitroCoral else WarningAmber,
                    radius = 3.dp.toPx(),
                    center = Offset(cx + blip.x * scale, cy + blip.z * scale)
                )
            }

            if (activeCp != null) {
                drawCircle(
                    color = ElectricCyan,
                    radius = 6.dp.toPx(),
                    center = Offset(cx + activeCp.x * scale, cy + activeCp.z * scale),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            val px = cx + st.x * scale
            val pz = cy + st.z * scale
            rotate(degrees = -st.yawDeg + 180f, pivot = Offset(px, pz)) {
                val p = Path().apply {
                    moveTo(px, pz - 7.dp.toPx())
                    lineTo(px + 5.dp.toPx(), pz + 5.dp.toPx())
                    lineTo(px - 5.dp.toPx(), pz + 5.dp.toPx())
                    close()
                }
                drawPath(p, ChampionshipGold)
            }
        }
    }
}

@Composable
private fun HoldActionCircle(
    modifier: Modifier = Modifier,
    activeColor: Color,
    onHoldChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            if (pressed) {
                pressed = false
                onHoldChange(false)
            }
        }
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (pressed) activeColor.copy(alpha = 0.42f) else MidnightAsphalt.copy(alpha = 0.72f))
            .border(2.dp, if (pressed) activeColor else Color.White.copy(alpha = 0.42f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChange(true)
                    try {
                        do {
                            val ev = awaitPointerEvent()
                        } while (ev.changes.any { it.pressed })
                    } finally {
                        pressed = false
                        onHoldChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun HoldActionRect(
    modifier: Modifier = Modifier,
    activeColor: Color,
    onHoldChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            if (pressed) {
                pressed = false
                onHoldChange(false)
            }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) activeColor.copy(alpha = 0.48f) else MidnightAsphalt.copy(alpha = 0.76f))
            .border(2.dp, if (pressed) activeColor else Color.White.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChange(true)
                    try {
                        do {
                            val ev = awaitPointerEvent()
                        } while (ev.changes.any { it.pressed })
                    } finally {
                        pressed = false
                        onHoldChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun VirtualSteeringWheel(
    onSteerChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var wheelAngleDeg by remember { mutableFloatStateOf(0f) }
    DisposableEffect(Unit) {
        onDispose {
            wheelAngleDeg = 0f
            onSteerChange(0f)
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MidnightAsphalt.copy(alpha = 0.65f))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        wheelAngleDeg = 0f
                        onSteerChange(0f)
                    },
                    onDragCancel = {
                        wheelAngleDeg = 0f
                        onSteerChange(0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val prevPos = change.position - dragAmount
                        val a1 = atan2((prevPos.y - center.y), (prevPos.x - center.x))
                        val a2 = atan2((change.position.y - center.y), (change.position.x - center.x))
                        var delta = Math.toDegrees((a2 - a1).toDouble()).toFloat()
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        wheelAngleDeg = (wheelAngleDeg + delta).coerceIn(-110f, 110f)
                        onSteerChange((wheelAngleDeg / 110f).coerceIn(-1f, 1f))
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 4.dp.toPx()
            rotate(wheelAngleDeg, pivot = Offset(cx, cy)) {
                drawCircle(color = ElectricCyan, radius = r, style = Stroke(width = 8.dp.toPx()))
                drawCircle(color = ChampionshipGold, radius = r * 0.25f)
                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.85f), Offset(cx, cy), Offset(cx, cy + r), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                val rad = Math.toRadians(-90.0)
                drawCircle(
                    color = ChampionshipGold,
                    radius = 5.dp.toPx(),
                    center = Offset(cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat())
                )
            }
        }
    }
}

@Composable
private fun ModalButton(
    label: String,
    containerColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = TextPrimary),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(48.dp).testTag(testTag)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color = TextPrimary) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
    }
}
