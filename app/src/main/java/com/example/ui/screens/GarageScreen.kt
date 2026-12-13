package com.example.ui.screens

import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.CareerState
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleSpec
import com.example.engine.FilamentGarageRenderer
import com.example.ui.theme.CardBorderCarbon
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldFuel
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.NitroCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GarageScreen(
    careerState: CareerState,
    garageMessage: String?,
    onSelectOrUnlock: (VehicleSpec) -> Unit,
    onUpgradeEngine: (String) -> Unit,
    onUpgradeNitro: (String) -> Unit,
    onClearMessage: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewVehicle by remember { mutableStateOf(careerState.selectedVehicle) }
    var rendererRef by remember { mutableStateOf<FilamentGarageRenderer?>(null) }

    BackHandler(onBack = onBack)

    LaunchedEffect(previewVehicle.id) {
        rendererRef?.showVehicle(previewVehicle)
        onClearMessage()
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
            rendererRef?.destroy()
            rendererRef = null
        }
    }

    val isUnlocked = careerState.unlockedVehicleIds.contains(previewVehicle.id)
    val isEquipped = careerState.selectedVehicle.id == previewVehicle.id
    val upgrade = careerState.vehicleUpgrades[previewVehicle.id]
    val engineLv = upgrade?.engineLevel ?: 1
    val nitroLv = upgrade?.nitroLevel ?: 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DeepCarbon)
                            .border(1.dp, CardBorderCarbon, CircleShape)
                            .testTag("garage_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to hub",
                            tint = TextPrimary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "3D GARAGE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Drag vehicle to inspect",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(DeepCarbon)
                        .border(1.dp, ChampionshipGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "$${careerState.credits}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampionshipGold
                    )
                }
            }

            // 3D Showroom Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, CardBorderCarbon, RoundedCornerShape(22.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            rendererRef?.onDragDelta(dragAmount)
                        }
                    }
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        SurfaceView(ctx).also { sv ->
                            val r = FilamentGarageRenderer(context, sv)
                            r.showVehicle(previewVehicle)
                            r.onResume()
                            rendererRef = r
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MidnightAsphalt.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = previewVehicle.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }

            // Vehicle Selector Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VehicleCatalog.all.forEach { spec ->
                    val selected = spec.id == previewVehicle.id
                    val owned = careerState.unlockedVehicleIds.contains(spec.id)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) NitroCoral else DeepCarbon)
                            .border(
                                1.dp,
                                if (selected) NitroCoral else CardBorderCarbon,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { previewVehicle = spec }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                            .testTag("garage_tab_${spec.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (!owned) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = spec.name.substringBefore(" "),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Details, Stats & Tuning Scrollable Card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(DeepCarbon)
                        .border(1.dp, CardBorderCarbon, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = previewVehicle.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        if (isEquipped) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Equipped",
                                    tint = EmeraldFuel,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "EQUIPPED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldFuel
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = previewVehicle.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(14.dp))

                    val speedRatio = ((previewVehicle.maxSpeedKmh * (1f + (engineLv - 1) * 0.08f)) / 260f).coerceIn(0f, 1f)
                    val accelRatio = ((previewVehicle.acceleration * (1f + (engineLv - 1) * 0.08f)) / 34f).coerceIn(0f, 1f)
                    val handlingRatio = (previewVehicle.handling / 3.5f).coerceIn(0f, 1f)
                    val nitroRatio = ((previewVehicle.nitroPower * (1f + (nitroLv - 1) * 0.07f)) / 1.85f).coerceIn(0f, 1f)

                    StatBarRow("TOP SPEED", "${(previewVehicle.maxSpeedKmh * (1f + (engineLv - 1) * 0.08f)).toInt()} km/h", speedRatio, NitroCoral)
                    StatBarRow("ACCELERATION", "Lv.$engineLv", accelRatio, ElectricCyan)
                    StatBarRow("HANDLING", "${String.format("%.1f", previewVehicle.handling)}G", handlingRatio, EmeraldFuel)
                    StatBarRow("NITRO SURGE", "Lv.$nitroLv", nitroRatio, ChampionshipGold)

                    if (isUnlocked) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val engCost = engineLv * 450
                            OutlinedButton(
                                onClick = { onUpgradeEngine(previewVehicle.id) },
                                enabled = engineLv < 5,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("upgrade_engine_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (engineLv >= 5) "ENGINE MAX" else "ENGINE $$engCost",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }

                            val nitCost = nitroLv * 400
                            OutlinedButton(
                                onClick = { onUpgradeNitro(previewVehicle.id) },
                                enabled = nitroLv < 5,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("upgrade_nitro_button"),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (nitroLv >= 5) "NITRO MAX" else "NITRO $$nitCost",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = garageMessage != null) {
                    Text(
                        text = garageMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(top = 10.dp, start = 4.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = { onSelectOrUnlock(previewVehicle) },
                    enabled = !isEquipped,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("garage_primary_action"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isUnlocked) ElectricCyan else NitroCoral,
                        contentColor = MidnightAsphalt
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = when {
                            isEquipped -> "CURRENTLY SELECTED"
                            isUnlocked -> "SELECT VEHICLE"
                            else -> "UNLOCK FOR $${previewVehicle.price}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isEquipped) TextSecondary else if (isUnlocked) MidnightAsphalt else TextPrimary
                    )
                }

                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun StatBarRow(
    label: String,
    valueText: String,
    progress: Float,
    color: androidx.compose.ui.graphics.Color
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = color)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = ElevatedCarbon
        )
    }
}
