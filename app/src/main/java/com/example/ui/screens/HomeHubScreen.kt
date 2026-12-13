package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CareerState
import com.example.data.local.MissionRecordEntity
import com.example.data.model.MedalTier
import com.example.data.model.MissionCatalog
import com.example.data.model.MissionSpec
import com.example.data.model.MissionType
import com.example.data.model.VehicleCatalog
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
fun HomeHubScreen(
    careerState: CareerState,
    onStartFreeRoam: () -> Unit,
    onStartMission: (MissionSpec) -> Unit,
    onOpenGarage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val totalStars = MissionCatalog.missions.sumOf {
        careerState.missionRecords[it.id]?.bestMedalRank ?: 0
    }
    val maxStars = MissionCatalog.missions.size * 3

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // HERO BANNER HEADER
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(276.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "PDG Racing coastal city highway",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MidnightAsphalt.copy(alpha = 0.45f),
                                        MidnightAsphalt.copy(alpha = 0.25f),
                                        MidnightAsphalt.copy(alpha = 0.96f),
                                        MidnightAsphalt
                                    )
                                )
                            )
                    )

                    // Top Status Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatPill(
                                icon = Icons.Rounded.EmojiEvents,
                                text = "$${careerState.credits}",
                                tint = ChampionshipGold
                            )
                            StatPill(
                                icon = Icons.Rounded.Star,
                                text = "$totalStars/$maxStars",
                                tint = ElectricCyan
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MidnightAsphalt.copy(alpha = 0.72f))
                                .border(1.dp, CardBorderCarbon, CircleShape)
                                .testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Open settings",
                                tint = TextPrimary
                            )
                        }
                    }

                    // Title & Active Ride Bottom Overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "PDG RACING",
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "OPEN WORLD • 3D STREET MISSIONS",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepCarbon.copy(alpha = 0.88f))
                                .border(1.dp, CardBorderCarbon, RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenGarage)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = NitroCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Active Ride: ${careerState.selectedVehicle.name}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "CHANGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            // PRIMARY ACTIONS: FREE ROAM + 3D GARAGE
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Free Roam Primary Card
                    Box(
                        modifier = Modifier
                            .weight(1.35f)
                            .height(114.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(NitroCoral, Color(0xFFD9381E))
                                )
                            )
                            .clickable(onClick = onStartFreeRoam)
                            .padding(16.dp)
                            .testTag("free_roam_button")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = "Free Roam",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "FREE ROAM",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Cruise, drift & refuel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // 3D Garage Card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(114.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ElevatedCarbon)
                            .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenGarage)
                            .padding(16.dp)
                            .testTag("garage_button")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "3D Garage",
                                tint = ElectricCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "3D GARAGE",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${careerState.unlockedVehicleIds.size}/3 Cars",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // CAREER STATS STRIP
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DeepCarbon)
                        .border(1.dp, CardBorderCarbon, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStatColumn("DISTANCE", String.format("%.1f km", careerState.totalDistanceKm))
                    MiniStatColumn("DRIFT PTS", "${careerState.totalDriftScore}")
                    MiniStatColumn("MISSIONS", "${careerState.missionsCompleted}")
                }
            }

            // MISSIONS SECTION HEADER
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STREET & RACING MISSIONS",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${MissionCatalog.missions.size} Events",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                }
            }

            // MISSION CARDS
            items(MissionCatalog.missions, key = { it.id }) { mission ->
                MissionCard(
                    mission = mission,
                    record = careerState.missionRecords[mission.id],
                    onPlay = { onStartMission(mission) }
                )
            }

            item {
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MidnightAsphalt.copy(alpha = 0.78f))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun MiniStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun MissionCard(
    mission: MissionSpec,
    record: MissionRecordEntity?,
    onPlay: () -> Unit
) {
    val medal = when (record?.bestMedalRank ?: 0) {
        3 -> MedalTier.GOLD
        2 -> MedalTier.SILVER
        1 -> MedalTier.BRONZE
        else -> MedalTier.NONE
    }
    val medalColor = when (medal) {
        MedalTier.GOLD -> ChampionshipGold
        MedalTier.SILVER -> Color(0xFFE2E8F0)
        MedalTier.BRONZE -> Color(0xFFCD7F32)
        MedalTier.NONE -> TextSecondary
    }
    val icon = when (mission.type) {
        MissionType.TIME_TRIAL -> Icons.Rounded.Timer
        MissionType.STREET_RACE -> Icons.Rounded.Flag
        MissionType.SHUTTLE_PICKUP -> Icons.AutoMirrored.Rounded.DirectionsRun
        MissionType.COURIER_DELIVERY -> Icons.Rounded.LocalShipping
        MissionType.DRIFT_SPEED -> Icons.Rounded.Speed
        MissionType.FREE_ROAM -> Icons.Rounded.Explore
    }
    val recCar = VehicleCatalog.byId(mission.recommendedVehicleId).name

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(DeepCarbon)
            .border(1.dp, CardBorderCarbon, RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay)
            .padding(16.dp)
            .testTag("mission_card_${mission.id}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedCarbon),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = mission.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Rec: $recCar",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }

                // Medal / Reward badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(medalColor.copy(alpha = 0.14f))
                        .border(1.dp, medalColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (medal == MedalTier.NONE) "+$${mission.rewardCredits}" else medal.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = medalColor
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = mission.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Gold ≤ ${mission.goldTimeSec.toInt()}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampionshipGold
                    )
                    if (record?.bestTimeSec != null) {
                        Text(
                            text = "Best ${String.format("%.1fs", record.bestTimeSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldFuel
                        )
                    }
                }

                Button(
                    onClick = onPlay,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NitroCoral),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "RACE",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
