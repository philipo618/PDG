package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CameraViewMode
import com.example.data.local.GameSettings
import com.example.data.local.SteeringMode
import com.example.data.model.CityWorldLayout
import com.example.data.model.MissionType
import com.example.engine.AiCarState
import com.example.engine.MissionProgress
import com.example.engine.PlayerTelemetry
import com.example.ui.theme.CardBorderCarbon
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldFuel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.NitroCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun DrivingHudOverlay(
    telemetry: PlayerTelemetry,
    missionProgress: MissionProgress,
    credits: Int,
    settings: GameSettings,
    aiCars: List<AiCarState>,
    onSteerLeftChange: (Boolean) -> Unit,
    onSteerRightChange: (Boolean) -> Unit,
    onSliderSteerChange: (Float) -> Unit,
    onGasChange: (Boolean) -> Unit,
    onBrakeChange: (Boolean) -> Unit,
    onNitroChange: (Boolean) -> Unit,
    onHandbrakeChange: (Boolean) -> Unit,
    onCycleCamera: () -> Unit,
    onPauseClick: () -> Unit
) {
    val mission = missionProgress.mission
    val isTimedMission = mission.type != MissionType.FREE_ROAM

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // TOP TELEMETRY BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Speedometer + Gear + Nitro/Fuel bars
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightAsphalt.copy(alpha = 0.78f))
                    .border(1.dp, CardBorderCarbon, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .width(168.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${telemetry.speedKmh.roundToInt()}",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 30.sp
                            ),
                            color = if (telemetry.isNitroActive) ElectricCyan else TextPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "KM/H",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NitroCoral.copy(alpha = 0.22f))
                            .border(1.dp, NitroCoral, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = telemetry.gear,
                            style = MaterialTheme.typography.labelLarge,
                            color = NitroCoral
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                // Nitro Gauge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Nitro level",
                        tint = ElectricCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    LinearProgressIndicator(
                        progress = { (telemetry.nitroPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = ElectricCyan,
                        trackColor = DeepCarbon
                    )
                }
                Spacer(Modifier.height(4.dp))
                // Fuel Gauge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocalGasStation,
                        contentDescription = "Fuel level",
                        tint = if (telemetry.fuelPct < 22f) CrimsonAlert else EmeraldFuel,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    LinearProgressIndicator(
                        progress = { (telemetry.fuelPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (telemetry.fuelPct < 22f) CrimsonAlert else EmeraldFuel,
                        trackColor = DeepCarbon
                    )
                }
            }

            // Center-Right: Mission Status / Credits + Action buttons
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Credits Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightAsphalt.copy(alpha = 0.78f))
                            .border(1.dp, ChampionshipGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$${credits}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampionshipGold
                        )
                    }

                    // Camera Switcher
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MidnightAsphalt.copy(alpha = 0.82f))
                            .border(1.dp, CardBorderCarbon, CircleShape)
                            .clickable(onClick = onCycleCamera)
                            .testTag("camera_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Switch camera view: ${settings.cameraMode.label}",
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Pause Button
                    IconButton(
                        onClick = onPauseClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MidnightAsphalt.copy(alpha = 0.82f))
                            .border(1.dp, CardBorderCarbon, CircleShape)
                            .testTag("pause_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause game",
                            tint = TextPrimary
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (isTimedMission) {
                    MissionObjectivePill(missionProgress, telemetry)
                } else if (settings.showMinimap) {
                    CityMiniMap(
                        player = telemetry,
                        missionProgress = missionProgress,
                        aiCars = aiCars
                    )
                }
            }
        }

        // Mini-map on left below speedometer during timed missions
        if (isTimedMission && settings.showMinimap) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 108.dp)
            ) {
                CityMiniMap(
                    player = telemetry,
                    missionProgress = missionProgress,
                    aiCars = aiCars
                )
            }
        }

        // CENTER BANNERS (Drift Combo, Petrol Refuel, Checkpoint Cleared)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = telemetry.isAtPetrolStation,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                BannerChip(
                    text = "AT PETROL BAY • REFUELING & NITRO",
                    accent = EmeraldFuel
                )
            }

            AnimatedVisibility(
                visible = telemetry.currentDriftPoints >= 30,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Spacer(Modifier.height(6.dp))
                BannerChip(
                    text = "DRIFT +${telemetry.currentDriftPoints}",
                    accent = ChampionshipGold
                )
            }

            val eventMsg = missionProgress.recentEventBanner
            AnimatedVisibility(
                visible = eventMsg != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Spacer(Modifier.height(6.dp))
                BannerChip(
                    text = eventMsg.orEmpty(),
                    accent = ElectricCyan
                )
            }
        }

        // BOTTOM DRIVING CONTROLS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Steering Controls
            if (settings.steeringMode == SteeringMode.BUTTONS) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoldActionPad(
                        label = null,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDesc = "Steer left",
                        accent = ElectricCyan,
                        width = 76.dp,
                        height = 76.dp,
                        testTag = "steer_left_button",
                        onPressedChange = onSteerLeftChange
                    )
                    HoldActionPad(
                        label = null,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDesc = "Steer right",
                        accent = ElectricCyan,
                        width = 76.dp,
                        height = 76.dp,
                        testTag = "steer_right_button",
                        onPressedChange = onSteerRightChange
                    )
                }
            } else {
                SteeringTouchSlider(
                    onSteerChange = onSliderSteerChange
                )
            }

            // Right: Nitro + Drift + Brake + Gas
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HoldActionPad(
                        label = "NITRO",
                        icon = Icons.Rounded.Bolt,
                        contentDesc = "Activate nitro boost",
                        accent = ElectricCyan,
                        width = 78.dp,
                        height = 54.dp,
                        testTag = "nitro_button",
                        onPressedChange = onNitroChange
                    )
                    HoldActionPad(
                        label = "DRIFT",
                        icon = Icons.Rounded.Speed,
                        contentDesc = "Handbrake drift",
                        accent = ChampionshipGold,
                        width = 78.dp,
                        height = 54.dp,
                        testTag = "handbrake_button",
                        onPressedChange = onHandbrakeChange
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HoldActionPad(
                        label = "BRAKE",
                        icon = null,
                        contentDesc = "Brake or reverse",
                        accent = CrimsonAlert,
                        width = 74.dp,
                        height = 78.dp,
                        testTag = "brake_button",
                        onPressedChange = onBrakeChange
                    )
                    HoldActionPad(
                        label = "GAS",
                        icon = null,
                        contentDesc = "Accelerate",
                        accent = NitroCoral,
                        width = 88.dp,
                        height = 90.dp,
                        testTag = "gas_button",
                        onPressedChange = onGasChange
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionObjectivePill(
    progress: MissionProgress,
    telemetry: PlayerTelemetry
) {
    val totalCp = progress.mission.checkpoints.size
    val currentCp = (progress.checkpointIndex + 1).coerceAtMost(totalCp)
    val secs = progress.remainingSec
    val timerColor = if (secs <= 12f) CrimsonAlert else TextPrimary

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightAsphalt.copy(alpha = 0.82f))
            .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.End
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = String.format("%.1fs", secs),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = timerColor
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "CP $currentCp/$totalCp",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Navigation,
                contentDescription = null,
                tint = ChampionshipGold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "${progress.distanceToTargetMeters.roundToInt()}m",
                style = MaterialTheme.typography.labelSmall,
                color = ChampionshipGold
            )
            if (progress.mission.type == MissionType.DRIFT_SPEED) {
                Spacer(Modifier.width(8.dp))
                val score = telemetry.totalDriftScore + telemetry.currentDriftPoints
                Text(
                    text = "PTS $score/${progress.mission.targetScore}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }
        }
    }
}

@Composable
private fun CityMiniMap(
    player: PlayerTelemetry,
    missionProgress: MissionProgress,
    aiCars: List<AiCarState>
) {
    val activeCp = missionProgress.mission.checkpoints.getOrNull(missionProgress.checkpointIndex)
    Box(
        modifier = Modifier
            .size(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MidnightAsphalt.copy(alpha = 0.82f))
            .border(1.5.dp, CardBorderCarbon, RoundedCornerShape(16.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val halfWorld = CityWorldLayout.WORLD_LIMIT

            fun toMap(wx: Float, wz: Float): Offset {
                val nx = ((wx + halfWorld) / (halfWorld * 2f)).coerceIn(0.04f, 0.96f)
                val ny = ((wz + halfWorld) / (halfWorld * 2f)).coerceIn(0.04f, 0.96f)
                return Offset(nx * w, ny * h)
            }

            // Road Grid lines
            for (coord in CityWorldLayout.intersectionCoords) {
                val pStartH = toMap(-44f, coord)
                val pEndH = toMap(44f, coord)
                drawLine(Color(0xFF334155), pStartH, pEndH, strokeWidth = 5f, cap = StrokeCap.Round)

                val pStartV = toMap(coord, -44f)
                val pEndV = toMap(coord, 44f)
                drawLine(Color(0xFF334155), pStartV, pEndV, strokeWidth = 5f, cap = StrokeCap.Round)
            }

            // Fuel Bays
            for (fz in CityWorldLayout.fuelZones) {
                drawCircle(
                    color = EmeraldFuel,
                    radius = 4.5f,
                    center = toMap(fz.x, fz.z)
                )
            }

            // AI Cars
            for (ai in aiCars) {
                drawCircle(
                    color = ChampionshipGold,
                    radius = 3.2f,
                    center = toMap(ai.x, ai.z)
                )
            }

            // Active Mission Checkpoint
            if (activeCp != null) {
                val cpOff = toMap(activeCp.x, activeCp.z)
                drawCircle(
                    color = ElectricCyan.copy(alpha = 0.35f),
                    radius = 9f,
                    center = cpOff
                )
                drawCircle(
                    color = ElectricCyan,
                    radius = 4.8f,
                    center = cpOff
                )
            }

            // Player Car Arrow
            val pOff = toMap(player.x, player.z)
            rotate(degrees = -player.yawDeg + 180f, pivot = pOff) {
                val path = Path().apply {
                    moveTo(pOff.x, pOff.y - 6.5f)
                    lineTo(pOff.x + 5f, pOff.y + 5.5f)
                    lineTo(pOff.x, pOff.y + 2.5f)
                    lineTo(pOff.x - 5f, pOff.y + 5.5f)
                    close()
                }
                drawPath(path, color = NitroCoral)
            }
        }
    }
}

@Composable
private fun BannerChip(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MidnightAsphalt.copy(alpha = 0.85f))
            .border(1.2.dp, accent, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
    }
}

@Composable
private fun HoldActionPad(
    label: String?,
    icon: ImageVector?,
    contentDesc: String,
    accent: Color,
    width: Dp,
    height: Dp,
    testTag: String,
    onPressedChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (pressed) accent.copy(alpha = 0.45f)
                else MidnightAsphalt.copy(alpha = 0.72f)
            )
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = if (pressed) accent else accent.copy(alpha = 0.65f),
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyDown = event.changes.any { it.pressed }
                        if (anyDown != pressed) {
                            pressed = anyDown
                            onPressedChange(anyDown)
                        }
                        if (event.type == PointerEventType.Release || event.type == PointerEventType.Exit) {
                            if (!event.changes.any { it.pressed } && pressed) {
                                pressed = false
                                onPressedChange(false)
                            }
                        }
                    }
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = if (pressed) TextPrimary else accent,
                    modifier = Modifier.size(if (label == null) 38.dp else 20.dp)
                )
            }
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (pressed) TextPrimary else accent
                )
            }
        }
    }
}

@Composable
private fun SteeringTouchSlider(onSteerChange: (Float) -> Unit) {
    var knobFrac by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .width(176.dp)
            .height(74.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MidnightAsphalt.copy(alpha = 0.78f))
            .border(1.5.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        knobFrac = 0f
                        onSteerChange(0f)
                    },
                    onDragCancel = {
                        knobFrac = 0f
                        onSteerChange(0f)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        knobFrac = (knobFrac + dragAmount / (size.width * 0.42f)).coerceIn(-1f, 1f)
                        onSteerChange(knobFrac)
                    }
                )
            }
            .testTag("steering_slider"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val cx = size.width / 2f
            drawLine(
                color = CardBorderCarbon,
                start = Offset(24f, cy),
                end = Offset(size.width - 24f, cy),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            val knobX = cx + knobFrac * (size.width * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(listOf(ElectricCyan, ElectricCyan.copy(alpha = 0.3f))),
                radius = 24f,
                center = Offset(knobX, cy)
            )
            drawCircle(
                color = TextPrimary,
                radius = 12f,
                center = Offset(knobX, cy),
                style = Stroke(width = 3f)
            )
        }
    }
}
